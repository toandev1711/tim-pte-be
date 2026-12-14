package vn.timpte.backend.testattempts.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

/** The grading of an attempt (saved, or the draft the form starts from). */
public record EvaluationView(
        JsonNode skillLevels,
        JsonNode skillComments,
        Integer overallLevel,
        String levelSummary,
        String learningOrientation,
        JsonNode recommendedCourses,
        JsonNode roadmap,
        String internalNote,
        @JsonProperty("isRoadmapAgreed") Boolean isRoadmapAgreed,
        Long quotedTuitionFee,
        String resultStatus,
        String gradedBy,
        String gradedAt) {
}
