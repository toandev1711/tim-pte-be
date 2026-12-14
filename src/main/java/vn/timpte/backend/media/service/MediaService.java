package vn.timpte.backend.media.service;

import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import vn.timpte.backend.media.dto.MediaFileResponse;

/**
 * Media library (§6.14). Limits follow OQ-10: images (JPG, PNG, WebP) up to 10 MB, MP4 videos up
 * to 100 MB, audio (MP3, M4A, WebM, OGG, WAV) up to 5 MB. Images arrive already resized by the admin
 * (BR-94: long side ≤ 1400px, JPEG ~0.82), which also sends {@code width} / {@code height}.
 */
public interface MediaService {

    /**
     * Stores an uploaded {@code file} (null: 422 VALIDATION_FAILED "Chưa chọn tệp."); 415
     * UNSUPPORTED_FILE_TYPE for other types, 413 FILE_TOO_LARGE over the type's limit.
     * {@code width} / {@code height} are kept when they are positive integers.
     */
    MediaFileResponse upload(MultipartFile file, String width, String height, String actorId);

    /**
     * An uploaded file, with byte ranges so audio and video can seek ({@code range} is the Range
     * header, or null); 404 MEDIA_NOT_FOUND otherwise.
     */
    ResponseEntity<?> open(String fileName, String range);
}
