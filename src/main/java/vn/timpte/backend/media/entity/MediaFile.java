package vn.timpte.backend.media.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import vn.timpte.backend.common.persistence.BaseEntity;

/** An uploaded file of the media library (§6.14), served from GET /v1/media/&lt;stored name&gt;. */
@Entity
@Table(name = "media_files")
public class MediaFile extends BaseEntity {

    @Column(length = 200)
    private String fileName;

    @Column(length = 100)
    private String mimeType;

    private Long sizeBytes;

    /** MediaType: IMAGE, VIDEO or AUDIO. */
    @Column(length = 20)
    private String mediaType;

    @Column(length = 300)
    private String url;

    private Integer width;

    private Integer height;

    @Column(length = 64)
    private String uploadedBy;

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public Long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public String getMediaType() {
        return mediaType;
    }

    public void setMediaType(String mediaType) {
        this.mediaType = mediaType;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public Integer getWidth() {
        return width;
    }

    public void setWidth(Integer width) {
        this.width = width;
    }

    public Integer getHeight() {
        return height;
    }

    public void setHeight(Integer height) {
        this.height = height;
    }

    public String getUploadedBy() {
        return uploadedBy;
    }

    public void setUploadedBy(String uploadedBy) {
        this.uploadedBy = uploadedBy;
    }
}
