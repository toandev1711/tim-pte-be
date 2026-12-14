package vn.timpte.backend.testattempts.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

/** PUT /evaluation: the saved grading and the attempt's grading status. */
public record EvaluationSaved(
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
        String gradedAt,
        String gradingStatus) {

    public static EvaluationSaved of(EvaluationView view, String gradingStatus) {
        return new EvaluationSaved(view.skillLevels(), view.skillComments(), view.overallLevel(), view.levelSummary(), view.learningOrientation(),
                view.recommendedCourses(), view.roadmap(), view.internalNote(), view.isRoadmapAgreed(), view.quotedTuitionFee(), view.resultStatus(),
                view.gradedBy(), view.gradedAt(), gradingStatus);
    }
}
