package vn.timpte.backend.casestudies.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

/**
 * A published story as the website reads it: without the verification flags, status, featured
 * student, teacher and audit actors; with its course (no slug when the course is hidden) and the
 * score gain.
 */
public record PublicCaseStudyResponse(
        String id,
        String slug,
        @JsonProperty("isFeatured") boolean isFeatured,
        String publishedAt,
        String studentName,
        String studentProfile,
        String segmentTag,
        String studyPurpose,
        String headline,
        String intro,
        String courseId,
        Integer startScore,
        Integer targetScore,
        Integer resultScore,
        String studyDurationText,
        String photoUrl,
        String context,
        String firstConsultQuote,
        JsonNode struggles,
        JsonNode assessment,
        JsonNode solutions,
        JsonNode mockScores,
        JsonNode milestones,
        JsonNode subScores,
        String resultSummary,
        String scoreReportImageUrl,
        JsonNode testimonials,
        String createdAt,
        String updatedAt,
        PublicCaseStudyCourse course,
        Integer scoreGain) {
}
