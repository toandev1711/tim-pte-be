package vn.timpte.backend.testattempts.dto;

/** Read Aloud (prompt = the passage) and Repeat Sentence (answerKey = the sentence). */
public record SpeakingAnswerView(
        String questionId,
        String questionCode,
        String section,
        String skill,
        String prompt,
        String answerKey,
        String audioUrl,
        Integer recordingAttempt,
        Long durationMs,
        boolean hasMicError) implements AnswerView {
}
