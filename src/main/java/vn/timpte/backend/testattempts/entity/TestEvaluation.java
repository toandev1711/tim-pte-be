package vn.timpte.backend.testattempts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.hibernate.Length;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.persistence.BaseEntity;
import vn.timpte.backend.common.persistence.JsonNodeConverter;
import vn.timpte.backend.common.util.Times;

/**
 * The grading of an attempt (BR-25 → BR-28): levels and comments per skill, the overall level,
 * the chosen courses and roadmap (snapshots, so the report does not change with the tables) and
 * the sales follow-up (fee, result status).
 */
@Entity
@Table(name = "test_evaluations")
public class TestEvaluation extends BaseEntity {

    /** Insertion order: the original list order, used to break ties when sorting. */
    @Column(name = "insert_seq")
    private Long insertSeq;

    @Column(length = 64)
    private String attemptId;

    /** { speaking, listening, reading, writing }: 1–4 or null. */
    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode skillLevels;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode skillComments;

    private Integer overallLevel;

    @Column(length = Length.LONG32)
    private String levelSummary;

    @Column(length = Length.LONG32)
    private String learningOrientation;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode recommendedCourses;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode roadmap;

    @Column(length = Length.LONG32)
    private String internalNote;

    private Boolean isRoadmapAgreed;

    private Long quotedTuitionFee;

    @Column(length = 32)
    private String resultStatus;

    @Column(length = 64)
    private String gradedBy;

    private Instant gradedAt;

    /** The record as the original API stored it (audit log). */
    public Map<String, Object> snapshot() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", getId());
        out.put("attemptId", attemptId);
        out.put("skillLevels", skillLevels);
        out.put("skillComments", skillComments);
        out.put("overallLevel", overallLevel);
        out.put("levelSummary", levelSummary);
        out.put("learningOrientation", learningOrientation);
        out.put("recommendedCourses", recommendedCourses);
        out.put("roadmap", roadmap);
        out.put("internalNote", internalNote);
        out.put("isRoadmapAgreed", isRoadmapAgreed);
        out.put("quotedTuitionFee", quotedTuitionFee);
        out.put("resultStatus", resultStatus);
        out.put("gradedBy", gradedBy);
        out.put("gradedAt", Times.iso(gradedAt));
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

    public JsonNode getSkillLevels() {
        return skillLevels;
    }

    public void setSkillLevels(JsonNode skillLevels) {
        this.skillLevels = skillLevels;
    }

    public JsonNode getSkillComments() {
        return skillComments;
    }

    public void setSkillComments(JsonNode skillComments) {
        this.skillComments = skillComments;
    }

    public Integer getOverallLevel() {
        return overallLevel;
    }

    public void setOverallLevel(Integer overallLevel) {
        this.overallLevel = overallLevel;
    }

    public String getLevelSummary() {
        return levelSummary;
    }

    public void setLevelSummary(String levelSummary) {
        this.levelSummary = levelSummary;
    }

    public String getLearningOrientation() {
        return learningOrientation;
    }

    public void setLearningOrientation(String learningOrientation) {
        this.learningOrientation = learningOrientation;
    }

    public JsonNode getRecommendedCourses() {
        return recommendedCourses;
    }

    public void setRecommendedCourses(JsonNode recommendedCourses) {
        this.recommendedCourses = recommendedCourses;
    }

    public JsonNode getRoadmap() {
        return roadmap;
    }

    public void setRoadmap(JsonNode roadmap) {
        this.roadmap = roadmap;
    }

    public String getInternalNote() {
        return internalNote;
    }

    public void setInternalNote(String internalNote) {
        this.internalNote = internalNote;
    }

    public Boolean getIsRoadmapAgreed() {
        return isRoadmapAgreed;
    }

    public void setIsRoadmapAgreed(Boolean isRoadmapAgreed) {
        this.isRoadmapAgreed = isRoadmapAgreed;
    }

    public Long getQuotedTuitionFee() {
        return quotedTuitionFee;
    }

    public void setQuotedTuitionFee(Long quotedTuitionFee) {
        this.quotedTuitionFee = quotedTuitionFee;
    }

    public String getResultStatus() {
        return resultStatus;
    }

    public void setResultStatus(String resultStatus) {
        this.resultStatus = resultStatus;
    }

    public String getGradedBy() {
        return gradedBy;
    }

    public void setGradedBy(String gradedBy) {
        this.gradedBy = gradedBy;
    }

    public Instant getGradedAt() {
        return gradedAt;
    }

    public void setGradedAt(Instant gradedAt) {
        this.gradedAt = gradedAt;
    }
}
