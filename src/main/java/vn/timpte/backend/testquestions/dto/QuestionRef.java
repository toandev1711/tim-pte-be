package vn.timpte.backend.testquestions.dto;

import java.util.List;
import tools.jackson.databind.JsonNode;

/**
 * A bank question as other modules (the placement-test attempts) read it.
 *
 * @param deleted whether the question was deleted (old answers still point at it)
 */
public record QuestionRef(
        String id,
        String code,
        String section,
        List<String> testTypes,
        String content,
        JsonNode options,
        Integer correctOptionIndex,
        String audioUrl,
        Long sortOrder,
        boolean isActive,
        boolean deleted) {
}
