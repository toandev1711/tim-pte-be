package vn.timpte.backend.posts.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import vn.timpte.backend.common.html.OutlineItem;

/** A published post on its article page: the card's fields plus the body and its outline. */
public record PostPublicDetail(
        String id,
        String slug,
        String category,
        String topic,
        String title,
        String excerpt,
        String bodyHtml,
        String coverImageUrl,
        String coverVideoUrl,
        String authorName,
        @JsonProperty("isFeatured") Boolean isFeatured,
        Integer featuredOrder,
        String publishedAt,
        String metaTitle,
        String metaDescription,
        Integer readingMinutes,
        Integer viewCount,
        List<OutlineItem> outline) {
}
