package vn.timpte.backend.courses.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import org.hibernate.Length;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.persistence.BaseEntity;
import vn.timpte.backend.common.persistence.JsonNodeConverter;

/**
 * A course page (ADMIN_SPEC.md §6.11). The page's lists (targets, duration matrix, audiences,
 * stages, outcomes, FAQs, tags) are stored as JSON. {@code tuitionFee} never leaves the admin API
 * (BR-60). {@code seq} keeps the order records were added in (the original list order).
 */
@Entity
@Table(name = "courses", indexes = @Index(name = "idx_courses_slug", columnList = "slug"))
public class Course extends BaseEntity {

    @Column(name = "seq")
    private Long seq;

    @Column(length = 80)
    private String slug;

    @Column(length = 150)
    private String name;

    @Column(length = 32)
    private String courseGroup;

    @Column(length = 32)
    private String programLine;

    @Column(length = 50)
    private String levelLabel;

    @Column(length = 150)
    private String certificatePurpose;

    @Column(length = 100)
    private String kicker;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode tags;

    @Column(length = 500)
    private String shortDescription;

    @Column(length = Length.LONG32)
    private String objective;

    @Column(length = 50)
    private String entryScoreText;

    @Column(length = 50)
    private String exitScoreText;

    @Column(length = 50)
    private String durationText;

    private Long tuitionFee;

    @Column(length = Length.LONG32)
    private String coverImageUrl;

    @Column(length = 16)
    private String durationMode;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode durationTargets;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode durationMatrix;

    @Column(length = 255)
    private String durationNote;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode audiences;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode stages;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode outcomes;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode faqs;

    private boolean isHidden;

    private Integer sortOrder;

    public Long getSeq() {
        return seq;
    }

    public void setSeq(Long seq) {
        this.seq = seq;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCourseGroup() {
        return courseGroup;
    }

    public void setCourseGroup(String courseGroup) {
        this.courseGroup = courseGroup;
    }

    public String getProgramLine() {
        return programLine;
    }

    public void setProgramLine(String programLine) {
        this.programLine = programLine;
    }

    public String getLevelLabel() {
        return levelLabel;
    }

    public void setLevelLabel(String levelLabel) {
        this.levelLabel = levelLabel;
    }

    public String getCertificatePurpose() {
        return certificatePurpose;
    }

    public void setCertificatePurpose(String certificatePurpose) {
        this.certificatePurpose = certificatePurpose;
    }

    public String getKicker() {
        return kicker;
    }

    public void setKicker(String kicker) {
        this.kicker = kicker;
    }

    public JsonNode getTags() {
        return tags;
    }

    public void setTags(JsonNode tags) {
        this.tags = tags;
    }

    public String getShortDescription() {
        return shortDescription;
    }

    public void setShortDescription(String shortDescription) {
        this.shortDescription = shortDescription;
    }

    public String getObjective() {
        return objective;
    }

    public void setObjective(String objective) {
        this.objective = objective;
    }

    public String getEntryScoreText() {
        return entryScoreText;
    }

    public void setEntryScoreText(String entryScoreText) {
        this.entryScoreText = entryScoreText;
    }

    public String getExitScoreText() {
        return exitScoreText;
    }

    public void setExitScoreText(String exitScoreText) {
        this.exitScoreText = exitScoreText;
    }

    public String getDurationText() {
        return durationText;
    }

    public void setDurationText(String durationText) {
        this.durationText = durationText;
    }

    public Long getTuitionFee() {
        return tuitionFee;
    }

    public void setTuitionFee(Long tuitionFee) {
        this.tuitionFee = tuitionFee;
    }

    public String getCoverImageUrl() {
        return coverImageUrl;
    }

    public void setCoverImageUrl(String coverImageUrl) {
        this.coverImageUrl = coverImageUrl;
    }

    public String getDurationMode() {
        return durationMode;
    }

    public void setDurationMode(String durationMode) {
        this.durationMode = durationMode;
    }

    public JsonNode getDurationTargets() {
        return durationTargets;
    }

    public void setDurationTargets(JsonNode durationTargets) {
        this.durationTargets = durationTargets;
    }

    public JsonNode getDurationMatrix() {
        return durationMatrix;
    }

    public void setDurationMatrix(JsonNode durationMatrix) {
        this.durationMatrix = durationMatrix;
    }

    public String getDurationNote() {
        return durationNote;
    }

    public void setDurationNote(String durationNote) {
        this.durationNote = durationNote;
    }

    public JsonNode getAudiences() {
        return audiences;
    }

    public void setAudiences(JsonNode audiences) {
        this.audiences = audiences;
    }

    public JsonNode getStages() {
        return stages;
    }

    public void setStages(JsonNode stages) {
        this.stages = stages;
    }

    public JsonNode getOutcomes() {
        return outcomes;
    }

    public void setOutcomes(JsonNode outcomes) {
        this.outcomes = outcomes;
    }

    public JsonNode getFaqs() {
        return faqs;
    }

    public void setFaqs(JsonNode faqs) {
        this.faqs = faqs;
    }

    public boolean getIsHidden() {
        return isHidden;
    }

    public void setIsHidden(boolean isHidden) {
        this.isHidden = isHidden;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }
}
