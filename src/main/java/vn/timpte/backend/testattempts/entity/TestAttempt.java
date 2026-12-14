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
 * A learner's placement-test attempt (ADMIN_SPEC.md §6.4, state machines 7.2 and 7.3). The site
 * authorises its calls with the access token issued on creation, stored here only as a SHA-256
 * hash; the report link carries {@code reportToken}.
 */
@Entity
@Table(name = "test_attempts")
public class TestAttempt extends BaseEntity {

    /** Insertion order: the original list order, used to break ties when sorting. */
    @Column(name = "insert_seq")
    private Long insertSeq;

    @Column(length = 16)
    private String attemptCode;

    @Column(length = 400)
    private String fullName;

    @Column(length = 64)
    private String phoneNumber;

    private Boolean hasConsent;

    private Instant consentedAt;

    @Column(name = "attempt_status", length = 32)
    private String status;

    @Column(length = 32)
    private String testType;

    @Column(length = 32)
    private String targetGroup;

    private Instant deviceCheckedAt;

    private Instant submittedAt;

    @Column(length = 32)
    private String gradingStatus;

    /** studyPurpose, targetScore, examTimeframe, studySchedule, priorExperience, wantsConsultation, submittedAt. */
    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode learningNeeds;

    @Column(length = 16)
    private String resultChannel;

    @Column(length = 600)
    private String resultEmail;

    @Column(length = 128)
    private String accessTokenHash;

    @Column(length = 128)
    private String reportToken;

    @Column(length = 512)
    private String reportPdfUrl;

    private Instant reportGeneratedAt;

    private Instant reportSentAt;

    @Column(length = 64)
    private String reportSentBy;

    /** The record as the original API stored it (audit log). */
    public Map<String, Object> snapshot() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", getId());
        out.put("attemptCode", attemptCode);
        out.put("fullName", fullName);
        out.put("phoneNumber", phoneNumber);
        out.put("hasConsent", hasConsent);
        out.put("consentedAt", Times.iso(consentedAt));
        out.put("status", status);
        out.put("testType", testType);
        out.put("targetGroup", targetGroup);
        out.put("deviceCheckedAt", Times.iso(deviceCheckedAt));
        out.put("submittedAt", Times.iso(submittedAt));
        out.put("gradingStatus", gradingStatus);
        out.put("learningNeeds", learningNeeds);
        out.put("resultChannel", resultChannel);
        out.put("resultEmail", resultEmail);
        out.put("accessTokenHash", accessTokenHash);
        out.put("reportToken", reportToken);
        out.put("reportPdfUrl", reportPdfUrl);
        out.put("reportGeneratedAt", Times.iso(reportGeneratedAt));
        out.put("reportSentAt", Times.iso(reportSentAt));
        out.put("reportSentBy", reportSentBy);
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

    public String getAttemptCode() {
        return attemptCode;
    }

    public void setAttemptCode(String attemptCode) {
        this.attemptCode = attemptCode;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public Boolean getHasConsent() {
        return hasConsent;
    }

    public void setHasConsent(Boolean hasConsent) {
        this.hasConsent = hasConsent;
    }

    public Instant getConsentedAt() {
        return consentedAt;
    }

    public void setConsentedAt(Instant consentedAt) {
        this.consentedAt = consentedAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getTestType() {
        return testType;
    }

    public void setTestType(String testType) {
        this.testType = testType;
    }

    public String getTargetGroup() {
        return targetGroup;
    }

    public void setTargetGroup(String targetGroup) {
        this.targetGroup = targetGroup;
    }

    public Instant getDeviceCheckedAt() {
        return deviceCheckedAt;
    }

    public void setDeviceCheckedAt(Instant deviceCheckedAt) {
        this.deviceCheckedAt = deviceCheckedAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getGradingStatus() {
        return gradingStatus;
    }

    public void setGradingStatus(String gradingStatus) {
        this.gradingStatus = gradingStatus;
    }

    public JsonNode getLearningNeeds() {
        return learningNeeds;
    }

    public void setLearningNeeds(JsonNode learningNeeds) {
        this.learningNeeds = learningNeeds;
    }

    public String getResultChannel() {
        return resultChannel;
    }

    public void setResultChannel(String resultChannel) {
        this.resultChannel = resultChannel;
    }

    public String getResultEmail() {
        return resultEmail;
    }

    public void setResultEmail(String resultEmail) {
        this.resultEmail = resultEmail;
    }

    public String getAccessTokenHash() {
        return accessTokenHash;
    }

    public void setAccessTokenHash(String accessTokenHash) {
        this.accessTokenHash = accessTokenHash;
    }

    public String getReportToken() {
        return reportToken;
    }

    public void setReportToken(String reportToken) {
        this.reportToken = reportToken;
    }

    public String getReportPdfUrl() {
        return reportPdfUrl;
    }

    public void setReportPdfUrl(String reportPdfUrl) {
        this.reportPdfUrl = reportPdfUrl;
    }

    public Instant getReportGeneratedAt() {
        return reportGeneratedAt;
    }

    public void setReportGeneratedAt(Instant reportGeneratedAt) {
        this.reportGeneratedAt = reportGeneratedAt;
    }

    public Instant getReportSentAt() {
        return reportSentAt;
    }

    public void setReportSentAt(Instant reportSentAt) {
        this.reportSentAt = reportSentAt;
    }

    public String getReportSentBy() {
        return reportSentBy;
    }

    public void setReportSentBy(String reportSentBy) {
        this.reportSentBy = reportSentBy;
    }
}
