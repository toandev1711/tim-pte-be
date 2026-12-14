package vn.timpte.backend.testattempts.dto;

import java.util.List;
import tools.jackson.databind.JsonNode;

/**
 * BR-27: the courses and roadmap that fit an overall level and the learner's target.
 *
 * @param targetScore  the learner's target, else the test's default
 * @param targetBucket the target rounded up to the recommendation table's buckets
 * @param roadmap      null when nothing fits (or no level yet)
 */
public record Recommendations(JsonNode targetScore, int targetBucket, List<CourseSuggestion> courses, RoadmapView roadmap) {

    public record CourseSuggestion(JsonNode courseKey, JsonNode courseName, JsonNode description, JsonNode groupDurationText,
                                   JsonNode groupSessionsText, JsonNode oneOnOneDurationText, JsonNode oneOnOneSessionsText) {
    }

    public record RoadmapView(JsonNode totalWeeksText, List<RoadmapPhaseView> phases) {
    }

    public record RoadmapPhaseView(JsonNode courseName, JsonNode phaseName, JsonNode description, JsonNode weeksText) {
    }
}
