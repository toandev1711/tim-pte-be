package vn.timpte.backend.casestudies.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

/**
 * A story as the admin API returns it: every stored field plus the display status (BR-83),
 * the section checklist (BR-82), the course name and the score gap / gain.
 */
public record CaseStudyResponse(
        String id,
        String slug,
        String status,
        @JsonProperty("isVerified") boolean isVerified,
        @JsonProperty("hasConsent") boolean hasConsent,
        @JsonProperty("isFeatured") boolean isFeatured,
        String publishedAt,
        String studentName,
        String featuredStudentId,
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
        String teacherName,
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
        String createdBy,
        String updatedAt,
        String updatedBy,
        String deletedAt,
        String displayStatus,
        SectionCompleteness sectionCompleteness,
        Integer completedSectionCount,
        String courseName,
        Integer scoreGap,
        Integer scoreGain) {
}
