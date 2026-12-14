package vn.timpte.backend.testattempts.dto;

import tools.jackson.databind.JsonNode;

/** A question of the learner's test (no answer key). */
public record PublicQuestionView(String id, String code, String section, String content, JsonNode options, String audioUrl, Long sortOrder) {
}
