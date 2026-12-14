package vn.timpte.backend.testattempts.dto;

/** BR-23, BR-24: the machine-marked parts; {@code reading} only for PTE 43+. */
public record AutoScore(WfdScore writeFromDictation, ReadingScore reading) {

    public record WfdScore(int correctWordCount, int totalWordCount, int suggestedLevel) {
    }

    /** {@code score} is out of 10 with one decimal. */
    public record ReadingScore(int correctCount, int totalCount, Number score, int suggestedLevel) {
    }
}
