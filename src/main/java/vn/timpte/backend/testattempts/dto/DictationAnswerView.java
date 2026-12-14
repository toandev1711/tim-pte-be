package vn.timpte.backend.testattempts.dto;

/** Write From Dictation, with the BR-23 word match against the sentence. */
public record DictationAnswerView(
        String questionId,
        String questionCode,
        String section,
        String skill,
        String prompt,
        String answerKey,
        String textAnswer,
        int listenCount,
        int correctWordCount,
        int totalWordCount) implements AnswerView {
}
