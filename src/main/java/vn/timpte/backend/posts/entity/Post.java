package vn.timpte.backend.posts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.Length;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.persistence.BaseEntity;
import vn.timpte.backend.common.persistence.JsonNodeConverter;

/**
 * An article of the news pages (ADMIN_SPEC.md §6.8). {@code listSeq} keeps the order records were
 * added in (seed order, then creation), which the lists use to break ties like the original API.
 */
@Entity
@Table(name = "posts")
public class Post extends BaseEntity {

    @Column(name = "list_seq", nullable = false)
    private long listSeq;

    @Column(length = 200)
    private String slug;

    @Column(length = 40)
    private String category;

    @Column(length = 100)
    private String topic;

    @Column(length = 200)
    private String title;

    @Column(length = 500)
    private String excerpt;

    @Column(length = Length.LONG32)
    private String bodyHtml;

    @Column(length = 1000)
    private String coverImageUrl;

    @Column(length = 1000)
    private String coverVideoUrl;

    @Column(length = 100)
    private String authorName;

    private Boolean isFeatured;

    private Integer featuredOrder;

    @Column(length = 20)
    private String status;

    private Instant publishedAt;

    private Instant scheduledAt;

    @Column(length = 120)
    private String metaTitle;

    @Column(length = 300)
    private String metaDescription;

    private Integer readingMinutes;

    private Integer viewCount;

    /** [{ id, type, fileName, url, sortOrder }] */
    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode mediaItems;

    public long getListSeq() {
        return listSeq;
    }

    public void setListSeq(long listSeq) {
        this.listSeq = listSeq;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getExcerpt() {
        return excerpt;
    }

    public void setExcerpt(String excerpt) {
        this.excerpt = excerpt;
    }

    public String getBodyHtml() {
        return bodyHtml;
    }

    public void setBodyHtml(String bodyHtml) {
        this.bodyHtml = bodyHtml;
    }

    public String getCoverImageUrl() {
        return coverImageUrl;
    }

    public void setCoverImageUrl(String coverImageUrl) {
        this.coverImageUrl = coverImageUrl;
    }

    public String getCoverVideoUrl() {
        return coverVideoUrl;
    }

    public void setCoverVideoUrl(String coverVideoUrl) {
        this.coverVideoUrl = coverVideoUrl;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public Boolean getIsFeatured() {
        return isFeatured;
    }

    public void setIsFeatured(Boolean isFeatured) {
        this.isFeatured = isFeatured;
    }

    public Integer getFeaturedOrder() {
        return featuredOrder;
    }

    public void setFeaturedOrder(Integer featuredOrder) {
        this.featuredOrder = featuredOrder;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(Instant scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public String getMetaTitle() {
        return metaTitle;
    }

    public void setMetaTitle(String metaTitle) {
        this.metaTitle = metaTitle;
    }

    public String getMetaDescription() {
        return metaDescription;
    }

    public void setMetaDescription(String metaDescription) {
        this.metaDescription = metaDescription;
    }

    public Integer getReadingMinutes() {
        return readingMinutes;
    }

    public void setReadingMinutes(Integer readingMinutes) {
        this.readingMinutes = readingMinutes;
    }

    public Integer getViewCount() {
        return viewCount;
    }

    public void setViewCount(Integer viewCount) {
        this.viewCount = viewCount;
    }

    public JsonNode getMediaItems() {
        return mediaItems;
    }

    public void setMediaItems(JsonNode mediaItems) {
        this.mediaItems = mediaItems;
    }
}
