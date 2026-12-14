package vn.timpte.backend.testattempts.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;

/** A Reading question: the options, the chosen one and the correct one. */
public record ReadingAnswerView(
        String questionId,
        String questionCode,
        String section,
        String skill,
        String prompt,
        JsonNode answerKey,
        JsonNode options,
        Integer selectedOptionIndex,
        @JsonProperty("isCorrect") boolean isCorrect) implements AnswerView {
}
