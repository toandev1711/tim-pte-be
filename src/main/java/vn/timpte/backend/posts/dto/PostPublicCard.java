package vn.timpte.backend.posts.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * A published post in the website's lists (no body, no outline). {@code publishedAt} is the
 * schedule of a scheduled post shown early; {@code coverImageUrl} falls back to the default cover.
 */
public record PostPublicCard(
        String id,
        String slug,
        String category,
        String topic,
        String title,
        String excerpt,
        String coverImageUrl,
        String coverVideoUrl,
        String authorName,
        @JsonProperty("isFeatured") Boolean isFeatured,
        Integer featuredOrder,
        String publishedAt,
        String metaTitle,
        String metaDescription,
        Integer readingMinutes,
        Integer viewCount) {
}
