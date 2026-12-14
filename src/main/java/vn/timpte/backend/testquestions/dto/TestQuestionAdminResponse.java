package vn.timpte.backend.testquestions.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

/** A question as the admin sees it: every stored field plus how often it was answered (FN-05). */
public record TestQuestionAdminResponse(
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
        String createdBy,
        String updatedAt,
        String updatedBy,
        String deletedAt,
        long answerCount,
        @JsonProperty("isInUse") boolean isInUse) {
}
