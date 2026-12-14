package vn.timpte.backend.courses.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

/** A course as the admin API returns it: every field (tuition fee included) plus its usage (BR-62). */
public record CourseResponse(
        String id,
        String slug,
        String name,
        String courseGroup,
        String programLine,
        String levelLabel,
        String certificatePurpose,
        String kicker,
        JsonNode tags,
        String shortDescription,
        String objective,
        String entryScoreText,
        String exitScoreText,
        String durationText,
        Long tuitionFee,
        String coverImageUrl,
        String durationMode,
        JsonNode durationTargets,
        JsonNode durationMatrix,
        String durationNote,
        JsonNode audiences,
        JsonNode stages,
        JsonNode outcomes,
        JsonNode faqs,
        @JsonProperty("isHidden") boolean isHidden,
        Integer sortOrder,
        String createdAt,
        String createdBy,
        String updatedAt,
        String updatedBy,
        String deletedAt,
        CourseUsageResponse usage) {
}
