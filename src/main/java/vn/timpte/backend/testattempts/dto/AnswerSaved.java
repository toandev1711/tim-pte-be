package vn.timpte.backend.testattempts.dto;

/** PUT /answers/:questionId. */
public record AnswerSaved(String questionId, String section, boolean hasAudio, String updatedAt) {
}
