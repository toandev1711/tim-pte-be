package vn.timpte.backend.media.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.util.WebUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.media.dto.MediaFileResponse;
import vn.timpte.backend.media.service.MediaService;
import vn.timpte.backend.security.CurrentUser;

/** Media library (§6.14): admin uploads, served back publicly. */
@RestController
public class MediaController {

    private static final String UNREADABLE = "Không đọc được tệp gửi lên.";

    private final MediaService media;
    private final JsonMapper mapper;

    public MediaController(MediaService media, JsonMapper mapper) {
        this.media = media;
        this.mapper = mapper;
    }

    /** multipart/form-data: {@code file} plus optional {@code width} / {@code height} → 201 MediaFile. */
    @PostMapping("/v1/admin/media")
    public ResponseEntity<ApiResponse<MediaFileResponse>> upload(HttpServletRequest request) throws IOException {
        String actorId = CurrentUser.get().id();
        MultipartHttpServletRequest multipart = WebUtils.getNativeRequest(request, MultipartHttpServletRequest.class);
        if (multipart == null) return notAForm(request, actorId);
        MultipartFile file;
        String width;
        String height;
        try {
            file = multipart.getFile("file");
            width = multipart.getParameter("width");
            height = multipart.getParameter("height");
        } catch (MaxUploadSizeExceededException e) {
            throw e;
        } catch (MultipartException e) {
            throw new AppException(ErrorCode.BAD_REQUEST, UNREADABLE);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(media.upload(file, width, height, actorId)));
    }

    /** Public: uploaded files, with byte ranges so audio and video can seek. */
    @GetMapping("/v1/media/{file}")
    public ResponseEntity<?> file(@PathVariable String file, @RequestHeader(value = HttpHeaders.RANGE, required = false) String range) {
        return media.open(file, range);
    }

    /**
     * A body that is not multipart, answered like the original API: its JSON is checked first
     * (400), an url-encoded form has no file (422), anything else cannot be read (400).
     */
    private ResponseEntity<ApiResponse<MediaFileResponse>> notAForm(HttpServletRequest request, String actorId) throws IOException {
        byte[] raw = request.getInputStream().readAllBytes();
        if (raw.length > 0) {
            JsonNode node;
            try {
                node = mapper.readTree(new String(raw, StandardCharsets.UTF_8));
            } catch (JacksonException e) {
                node = null;
            }
            if (node == null || node.isMissingNode()) throw new AppException(ErrorCode.BAD_REQUEST, "Nội dung gửi lên không phải JSON hợp lệ.");
            if (!node.isObject()) throw new AppException(ErrorCode.BAD_REQUEST, "Nội dung gửi lên phải là một object JSON.");
        }
        String type = request.getContentType() == null ? "" : request.getContentType().toLowerCase(Locale.ROOT);
        if (type.startsWith("application/x-www-form-urlencoded")) media.upload(null, null, null, actorId);
        throw new AppException(ErrorCode.BAD_REQUEST, UNREADABLE);
    }
}
