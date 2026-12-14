package vn.timpte.backend.media.service.impl;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.nio.channels.Channels;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.exception.ErrorDetail;
import vn.timpte.backend.common.storage.FileStorage;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.media.dto.MediaFileResponse;
import vn.timpte.backend.media.entity.MediaFile;
import vn.timpte.backend.media.repository.MediaFileRepository;
import vn.timpte.backend.media.service.MediaService;

@Service
public class MediaServiceImpl implements MediaService {

    /** Folder of {@link FileStorage} holding the uploads. */
    static final String FOLDER = "uploads";
    private static final long MB = 1024 * 1024;
    private static final String CACHE_CONTROL = "public, max-age=31536000, immutable";
    private static final Pattern STORED_NAME = Pattern.compile("[A-Za-z0-9_-]+\\.[A-Za-z0-9_]+");
    /** The one Range form the original API honours. */
    private static final Pattern BYTE_RANGE = Pattern.compile("bytes=([0-9]*)-([0-9]*)");
    /** Leading / trailing white space as JavaScript's Number() ignores it. */
    private static final Pattern JS_SPACE = Pattern.compile(
            "^[\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]+|[\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]+$");
    private static final Pattern DECIMAL = Pattern.compile("[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?");

    private record UploadType(String extension, String mediaType, int limitMb) {
    }

    /** Accepted MIME types: stored extension, MediaType and size limit in MB (OQ-10). */
    private static final Map<String, UploadType> TYPES = new LinkedHashMap<>();
    /** Extension → Content-Type when serving (the last type of an extension wins: m4a is audio/x-m4a). */
    private static final Map<String, String> CONTENT_TYPES = new LinkedHashMap<>();

    static {
        TYPES.put("image/jpeg", new UploadType("jpg", "IMAGE", 10));
        TYPES.put("image/png", new UploadType("png", "IMAGE", 10));
        TYPES.put("image/webp", new UploadType("webp", "IMAGE", 10));
        TYPES.put("video/mp4", new UploadType("mp4", "VIDEO", 100));
        TYPES.put("audio/mpeg", new UploadType("mp3", "AUDIO", 5));
        TYPES.put("audio/mp4", new UploadType("m4a", "AUDIO", 5));
        TYPES.put("audio/x-m4a", new UploadType("m4a", "AUDIO", 5));
        TYPES.put("audio/webm", new UploadType("webm", "AUDIO", 5));
        TYPES.put("audio/ogg", new UploadType("ogg", "AUDIO", 5));
        TYPES.put("audio/wav", new UploadType("wav", "AUDIO", 5));
        TYPES.forEach((type, upload) -> CONTENT_TYPES.put(upload.extension(), type));
    }

    private final MediaFileRepository repository;
    private final FileStorage storage;
    private final Clock clock;

    public MediaServiceImpl(MediaFileRepository repository, FileStorage storage, Clock clock) {
        this.repository = repository;
        this.storage = storage;
        this.clock = clock;
    }

    @Override
    @Transactional
    public MediaFileResponse upload(MultipartFile file, String width, String height, String actorId) {
        if (file == null) throw new AppException(ErrorCode.VALIDATION_FAILED, "Chưa chọn tệp.", List.of(ErrorDetail.of("file", "REQUIRED")));
        String mimeType = mimeTypeOf(file.getContentType());
        UploadType type = TYPES.get(mimeType);
        if (type == null) {
            throw new AppException(ErrorCode.UNSUPPORTED_FILE_TYPE, "Định dạng chưa hỗ trợ. Ảnh: JPG, PNG, WebP · Video: MP4 · Âm thanh: MP3, M4A, WebM.");
        }
        if (file.getSize() > type.limitMb() * MB) throw new AppException(ErrorCode.FILE_TOO_LARGE, "Tệp vượt quá " + type.limitMb() + " MB.");

        String id = UUID.randomUUID().toString();
        String stored = id + "." + type.extension();
        try {
            storage.save(FOLDER, stored, file.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String name = file.getOriginalFilename() == null || file.getOriginalFilename().isEmpty() ? stored : file.getOriginalFilename();
        Instant now = clock.instant().truncatedTo(ChronoUnit.MILLIS);
        MediaFile media = new MediaFile();
        media.setId(id);
        media.setFileName(name.length() > 200 ? name.substring(0, 200) : name);
        media.setMimeType(mimeType);
        media.setSizeBytes(file.getSize());
        media.setMediaType(type.mediaType());
        media.setUrl("/api/v1/media/" + stored);
        media.setWidth(dimension(width));
        media.setHeight(dimension(height));
        media.setUploadedBy(actorId);
        media.setCreatedAt(now);
        media.setCreatedBy(actorId);
        media.setUpdatedAt(now);
        media.setUpdatedBy(actorId);
        repository.save(media);
        return new MediaFileResponse(media.getId(), media.getFileName(), media.getMimeType(), media.getSizeBytes(), media.getMediaType(),
                media.getUrl(), media.getWidth(), media.getHeight(), media.getUploadedBy(), Times.iso(media.getCreatedAt()));
    }

    @Override
    public ResponseEntity<?> open(String fileName, String range) {
        String contentType = fileName != null && STORED_NAME.matcher(fileName).matches()
                ? CONTENT_TYPES.get(fileName.substring(fileName.lastIndexOf('.') + 1)) : null;
        if (contentType == null || !storage.exists(FOLDER, fileName)) throw new AppException(ErrorCode.MEDIA_NOT_FOUND);
        Path path = storage.resolve(FOLDER, fileName);
        if (range == null) return storage.serve(path, contentType, CACHE_CONTROL);
        return ranged(path, contentType, range);
    }

    /**
     * A request with a Range header, answered like the original streamFile(): only one
     * {@code bytes=start-end} range is honoured (206, or 416 with an empty body when it cannot be
     * satisfied); any other value is ignored and the whole file is sent (200).
     */
    private static ResponseEntity<?> ranged(Path path, String contentType, String range) {
        long size;
        try {
            size = Files.size(path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(contentType));
        headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");
        headers.set(HttpHeaders.CACHE_CONTROL, CACHE_CONTROL);
        Matcher bytes = BYTE_RANGE.matcher(range);
        if (!bytes.matches()) {
            // Sent whole as an InputStreamResource, to which Spring does not apply the Range header.
            headers.setContentLength(size);
            return ResponseEntity.ok().headers(headers).body(new InputStreamResource(stream(path, 0, size)));
        }
        String from = bytes.group(1);
        String to = bytes.group(2);
        double start = !from.isEmpty() ? Double.parseDouble(from) : Math.max(0, size - (to.isEmpty() ? 0 : Double.parseDouble(to)));
        double end = !from.isEmpty() && !to.isEmpty() ? Math.min(Double.parseDouble(to), size - 1) : size - 1;
        if (start >= size || start > end) {
            headers.set(HttpHeaders.CONTENT_RANGE, "bytes */" + size);
            headers.setContentLength(0);
            return ResponseEntity.status(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE).headers(headers).build();
        }
        long first = (long) start;
        long last = (long) end;
        headers.set(HttpHeaders.CONTENT_RANGE, "bytes " + first + "-" + last + "/" + size);
        headers.setContentLength(last - first + 1);
        return ResponseEntity.status(HttpStatus.PARTIAL_CONTENT).headers(headers)
                .body(new InputStreamResource(stream(path, first, last - first + 1)));
    }

    /** {@code length} bytes of the file from {@code position}, read as the response is written. */
    private static InputStream stream(Path path, long position, long length) {
        try {
            SeekableByteChannel channel = Files.newByteChannel(path).position(position);
            return new FilterInputStream(Channels.newInputStream(channel)) {
                private long left = length;

                @Override
                public int read() throws IOException {
                    if (left <= 0) return -1;
                    int b = super.read();
                    if (b >= 0) left--;
                    return b;
                }

                @Override
                public int read(byte[] buffer, int offset, int count) throws IOException {
                    if (left <= 0) return -1;
                    int n = super.read(buffer, offset, (int) Math.min(count, left));
                    if (n > 0) left -= n;
                    return n;
                }
            };
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The part's type as a browser's File reports it: lower case, text/plain when absent, "" when not printable ASCII. */
    private static String mimeTypeOf(String contentType) {
        if (contentType == null) return "text/plain";
        for (int i = 0; i < contentType.length(); i++) {
            char c = contentType.charAt(i);
            if (c < 0x20 || c > 0x7E) return "";
        }
        return contentType.toLowerCase(Locale.ROOT);
    }

    /** A positive integer form field (JavaScript's Number() of the text), else null. */
    static Integer dimension(String value) {
        if (value == null) return null;
        String text = JS_SPACE.matcher(value).replaceAll("");
        if (text.isEmpty()) return null;
        double number;
        try {
            if (text.matches("0[xX][0-9a-fA-F]+")) number = Long.parseLong(text.substring(2), 16);
            else if (text.matches("0[oO][0-7]+")) number = Long.parseLong(text.substring(2), 8);
            else if (text.matches("0[bB][01]+")) number = Long.parseLong(text.substring(2), 2);
            else if (DECIMAL.matcher(text).matches()) number = Double.parseDouble(text);
            else return null;
        } catch (NumberFormatException e) {
            return null;
        }
        return number > 0 && number == Math.rint(number) && number <= Integer.MAX_VALUE ? (int) number : null;
    }
}
