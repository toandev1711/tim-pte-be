package vn.timpte.backend.posts.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.html.OutlineItem;

/**
 * A post as the admin sees it: every stored field plus {@code effectiveStatus} (BR-41), the
 * body's {@code outline} and the publish checklist (BR-44, warnings only).
 */
public record PostAdminResponse(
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
        String status,
        String publishedAt,
        String scheduledAt,
        String metaTitle,
        String metaDescription,
        Integer readingMinutes,
        Integer viewCount,
        JsonNode mediaItems,
        String createdAt,
        String createdBy,
        String updatedAt,
        String updatedBy,
        String deletedAt,
        String effectiveStatus,
        List<OutlineItem> outline,
        List<PublishCheck> publishChecklist,
        int passedCount) {
}
