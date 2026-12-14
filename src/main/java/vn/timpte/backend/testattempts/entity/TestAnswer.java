package vn.timpte.backend.testattempts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.LinkedHashMap;
import java.util.Map;
import org.hibernate.Length;
import vn.timpte.backend.common.persistence.BaseEntity;
import vn.timpte.backend.common.util.Times;

/**
 * One answer of an attempt (one per question): the recording of Read Aloud / Repeat Sentence
 * ({@code audioPath} under the storage folder), the text of Write From Dictation / Writing or the
 * chosen Reading option.
 */
@Entity
@Table(name = "test_answers")
public class TestAnswer extends BaseEntity {

    /** Insertion order: the original list order, used to break ties when sorting. */
    @Column(name = "insert_seq")
    private Long insertSeq;

    @Column(length = 64)
    private String attemptId;

    @Column(length = 64)
    private String questionId;

    @Column(name = "answer_section", length = 32)
    private String section;

    @Column(length = Length.LONG32)
    private String textAnswer;

    private Integer selectedOptionIndex;

    private Integer listenCount;

    private Long durationMs;

    @Column(length = 512)
    private String audioUrl;

    /** "recordings/<attemptId>/<questionId>.<ext>", relative to the storage folder. */
    @Column(length = 512)
    private String audioPath;

    private Integer recordingAttempt;

    private Boolean hasMicError;

    /** The record as the original API stored it (audit log). */
    public Map<String, Object> snapshot() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", getId());
        out.put("attemptId", attemptId);
        out.put("questionId", questionId);
        out.put("section", section);
        out.put("textAnswer", textAnswer);
        out.put("selectedOptionIndex", selectedOptionIndex);
        out.put("listenCount", listenCount);
        out.put("durationMs", durationMs);
        out.put("audioUrl", audioUrl);
        out.put("audioPath", audioPath);
        out.put("recordingAttempt", recordingAttempt);
        out.put("hasMicError", hasMicError);
        out.put("createdAt", Times.iso(getCreatedAt()));
        out.put("createdBy", getCreatedBy());
        out.put("updatedAt", Times.iso(getUpdatedAt()));
        out.put("updatedBy", getUpdatedBy());
        out.put("deletedAt", Times.iso(getDeletedAt()));
        return out;
    }

    public Long getInsertSeq() {
        return insertSeq;
    }

    public void setInsertSeq(Long insertSeq) {
        this.insertSeq = insertSeq;
    }

    public String getAttemptId() {
        return attemptId;
    }

    public void setAttemptId(String attemptId) {
        this.attemptId = attemptId;
    }

    public String getQuestionId() {
        return questionId;
    }

    public void setQuestionId(String questionId) {
        this.questionId = questionId;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        this.section = section;
    }

    public String getTextAnswer() {
        return textAnswer;
    }

    public void setTextAnswer(String textAnswer) {
        this.textAnswer = textAnswer;
    }

    public Integer getSelectedOptionIndex() {
        return selectedOptionIndex;
    }

    public void setSelectedOptionIndex(Integer selectedOptionIndex) {
        this.selectedOptionIndex = selectedOptionIndex;
    }

    public Integer getListenCount() {
        return listenCount;
    }

    public void setListenCount(Integer listenCount) {
        this.listenCount = listenCount;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public String getAudioPath() {
        return audioPath;
    }

    public void setAudioPath(String audioPath) {
        this.audioPath = audioPath;
    }

    public Integer getRecordingAttempt() {
        return recordingAttempt;
    }

    public void setRecordingAttempt(Integer recordingAttempt) {
        this.recordingAttempt = recordingAttempt;
    }

    public Boolean getHasMicError() {
        return hasMicError;
    }

    public void setHasMicError(Boolean hasMicError) {
        this.hasMicError = hasMicError;
    }
}
