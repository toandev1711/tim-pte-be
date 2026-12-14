package vn.timpte.backend.testattempts.dto;

/**
 * One answer as the admin and the report's answer page show it. The shape depends on the
 * section: {@link SpeakingAnswerView} (Read Aloud, Repeat Sentence), {@link DictationAnswerView},
 * {@link ReadingAnswerView} and {@link WritingAnswerView}.
 */
public sealed interface AnswerView permits SpeakingAnswerView, DictationAnswerView, ReadingAnswerView, WritingAnswerView {

    String questionId();

    String section();
}
