package vn.timpte.backend.testattempts.dto;

import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/** GET /v1/admin/test-reference: the rubric and comment templates of one test type. */
public record TestReference(String testType, List<String> skills, Map<String, String> levelNames, List<Rubric> rubrics,
                            List<FeedbackTemplate> feedbackTemplates) {

    public record Rubric(JsonNode id, JsonNode skill, JsonNode taskName, JsonNode graderType, JsonNode levelCriteria) {
    }

    public record FeedbackTemplate(JsonNode templateKey, JsonNode level, JsonNode content) {
    }
}
