package vn.timpte.backend.courses.dto;

import tools.jackson.databind.JsonNode;

/**
 * A visible course as the website reads it: no tuition fee (BR-60), no hidden flag, no
 * {@code createdBy} / {@code updatedBy} / {@code deletedAt}.
 */
public record PublicCourseResponse(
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
        String coverImageUrl,
        String durationMode,
        JsonNode durationTargets,
        JsonNode durationMatrix,
        String durationNote,
        JsonNode audiences,
        JsonNode stages,
        JsonNode outcomes,
        JsonNode faqs,
        Integer sortOrder,
        String createdAt,
        String updatedAt) {
}
