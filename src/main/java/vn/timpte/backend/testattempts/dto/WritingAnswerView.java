package vn.timpte.backend.testattempts.dto;

/** Writing (and any other section): the prompt and the text written. */
public record WritingAnswerView(
        String questionId,
        String questionCode,
        String section,
        String skill,
        String prompt,
        String answerKey,
        String textAnswer,
        Long durationMs) implements AnswerView {
}
