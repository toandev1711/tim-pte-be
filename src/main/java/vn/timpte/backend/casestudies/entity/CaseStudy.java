package vn.timpte.backend.casestudies.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.Length;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.persistence.BaseEntity;
import vn.timpte.backend.common.persistence.JsonNodeConverter;

/**
 * A learner's story (ADMIN_SPEC.md §6.13): sections 01 → 07. The lists and the assessment block
 * are stored as JSON. {@code seq} keeps the order records were added in (the original list order).
 */
@Entity
@Table(name = "case_studies", indexes = {
        @Index(name = "idx_case_studies_slug", columnList = "slug"),
        @Index(name = "idx_case_studies_course", columnList = "courseId")})
public class CaseStudy extends BaseEntity {

    @Column(name = "seq")
    private Long seq;

    @Column(length = 80)
    private String slug;

    /** DRAFT or PUBLISHED (7.6). */
    @Column(length = 16)
    private String status;

    private boolean isVerified;

    private boolean hasConsent;

    private boolean isFeatured;

    private Instant publishedAt;

    @Column(length = 100)
    private String studentName;

    @Column(length = Length.LONG32)
    private String featuredStudentId;

    @Column(length = 150)
    private String studentProfile;

    @Column(length = 100)
    private String segmentTag;

    @Column(length = 32)
    private String studyPurpose;

    @Column(length = 200)
    private String headline;

    @Column(length = Length.LONG32)
    private String intro;

    @Column(length = 64)
    private String courseId;

    private Integer startScore;

    private Integer targetScore;

    private Integer resultScore;

    @Column(length = 50)
    private String studyDurationText;

    @Column(length = Length.LONG32)
    private String photoUrl;

    @Column(length = 100)
    private String teacherName;

    @Column(length = Length.LONG32)
    private String context;

    @Column(length = Length.LONG32)
    private String firstConsultQuote;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode struggles;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode assessment;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode solutions;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode mockScores;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode milestones;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode subScores;

    @Column(length = Length.LONG32)
    private String resultSummary;

    @Column(length = Length.LONG32)
    private String scoreReportImageUrl;

    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode testimonials;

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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean getIsVerified() {
        return isVerified;
    }

    public void setIsVerified(boolean isVerified) {
        this.isVerified = isVerified;
    }

    public boolean getHasConsent() {
        return hasConsent;
    }

    public void setHasConsent(boolean hasConsent) {
        this.hasConsent = hasConsent;
    }

    public boolean getIsFeatured() {
        return isFeatured;
    }

    public void setIsFeatured(boolean isFeatured) {
        this.isFeatured = isFeatured;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Instant publishedAt) {
        this.publishedAt = publishedAt;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getFeaturedStudentId() {
        return featuredStudentId;
    }

    public void setFeaturedStudentId(String featuredStudentId) {
        this.featuredStudentId = featuredStudentId;
    }

    public String getStudentProfile() {
        return studentProfile;
    }

    public void setStudentProfile(String studentProfile) {
        this.studentProfile = studentProfile;
    }

    public String getSegmentTag() {
        return segmentTag;
    }

    public void setSegmentTag(String segmentTag) {
        this.segmentTag = segmentTag;
    }

    public String getStudyPurpose() {
        return studyPurpose;
    }

    public void setStudyPurpose(String studyPurpose) {
        this.studyPurpose = studyPurpose;
    }

    public String getHeadline() {
        return headline;
    }

    public void setHeadline(String headline) {
        this.headline = headline;
    }

    public String getIntro() {
        return intro;
    }

    public void setIntro(String intro) {
        this.intro = intro;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public Integer getStartScore() {
        return startScore;
    }

    public void setStartScore(Integer startScore) {
        this.startScore = startScore;
    }

    public Integer getTargetScore() {
        return targetScore;
    }

    public void setTargetScore(Integer targetScore) {
        this.targetScore = targetScore;
    }

    public Integer getResultScore() {
        return resultScore;
    }

    public void setResultScore(Integer resultScore) {
        this.resultScore = resultScore;
    }

    public String getStudyDurationText() {
        return studyDurationText;
    }

    public void setStudyDurationText(String studyDurationText) {
        this.studyDurationText = studyDurationText;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public String getTeacherName() {
        return teacherName;
    }

    public void setTeacherName(String teacherName) {
        this.teacherName = teacherName;
    }

    public String getContext() {
        return context;
    }

    public void setContext(String context) {
        this.context = context;
    }

    public String getFirstConsultQuote() {
        return firstConsultQuote;
    }

    public void setFirstConsultQuote(String firstConsultQuote) {
        this.firstConsultQuote = firstConsultQuote;
    }

    public JsonNode getStruggles() {
        return struggles;
    }

    public void setStruggles(JsonNode struggles) {
        this.struggles = struggles;
    }

    public JsonNode getAssessment() {
        return assessment;
    }

    public void setAssessment(JsonNode assessment) {
        this.assessment = assessment;
    }

    public JsonNode getSolutions() {
        return solutions;
    }

    public void setSolutions(JsonNode solutions) {
        this.solutions = solutions;
    }

    public JsonNode getMockScores() {
        return mockScores;
    }

    public void setMockScores(JsonNode mockScores) {
        this.mockScores = mockScores;
    }

    public JsonNode getMilestones() {
        return milestones;
    }

    public void setMilestones(JsonNode milestones) {
        this.milestones = milestones;
    }

    public JsonNode getSubScores() {
        return subScores;
    }

    public void setSubScores(JsonNode subScores) {
        this.subScores = subScores;
    }

    public String getResultSummary() {
        return resultSummary;
    }

    public void setResultSummary(String resultSummary) {
        this.resultSummary = resultSummary;
    }

    public String getScoreReportImageUrl() {
        return scoreReportImageUrl;
    }

    public void setScoreReportImageUrl(String scoreReportImageUrl) {
        this.scoreReportImageUrl = scoreReportImageUrl;
    }

    public JsonNode getTestimonials() {
        return testimonials;
    }

    public void setTestimonials(JsonNode testimonials) {
        this.testimonials = testimonials;
    }
}
