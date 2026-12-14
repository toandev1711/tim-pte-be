package vn.timpte.backend.testquestions.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

/**
 * A question as the website reads it (GET /v1/public/test-questions). The demo marks Reading in
 * the browser, so the key ({@code correctOptionIndex}) is still sent.
 */
public record TestQuestionPublicResponse(
        String id,
        String code,
        String section,
        JsonNode testTypes,
        String content,
        JsonNode options,
        Integer correctOptionIndex,
        String audioUrl,
        Long sortOrder,
        @JsonProperty("isActive") Boolean isActive,
        String createdAt,
        String updatedAt) {
}
