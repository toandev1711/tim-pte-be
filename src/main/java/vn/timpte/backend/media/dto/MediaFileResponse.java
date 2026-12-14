package vn.timpte.backend.media.dto;

/** MediaFile (§6.14) as the admin receives it after an upload. */
public record MediaFileResponse(
        String id,
        String fileName,
        String mimeType,
        Long sizeBytes,
        String mediaType,
        String url,
        Integer width,
        Integer height,
        String uploadedBy,
        String createdAt) {
}
