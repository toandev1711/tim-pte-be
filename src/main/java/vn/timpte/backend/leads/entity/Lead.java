package vn.timpte.backend.leads.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import vn.timpte.backend.common.persistence.BaseEntity;

/**
 * A consultation request sent from a form of the website (ADMIN_SPEC.md §6.3, FN-03).
 * {@code seq} keeps the order records were added in (the original list order).
 */
@Entity
@Table(name = "leads")
public class Lead extends BaseEntity {

    @Column(name = "seq")
    private Long seq;

    @Column(length = 100)
    private String fullName;

    @Column(length = 32)
    private String phoneNumber;

    @Column(length = 100)
    private String programName;

    /** {@code courses.id} when sent from a course page. */
    @Column(length = 64)
    private String programId;

    @Column(length = 255)
    private String goal;

    @Column(length = 32)
    private String targetTimeframe;

    @Column(length = 255)
    private String source;

    @Column(length = 32)
    private String status;

    private Instant statusChangedAt;

    public Long getSeq() {
        return seq;
    }

    public void setSeq(Long seq) {
        this.seq = seq;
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

    public String getProgramName() {
        return programName;
    }

    public void setProgramName(String programName) {
        this.programName = programName;
    }

    public String getProgramId() {
        return programId;
    }

    public void setProgramId(String programId) {
        this.programId = programId;
    }

    public String getGoal() {
        return goal;
    }

    public void setGoal(String goal) {
        this.goal = goal;
    }

    public String getTargetTimeframe() {
        return targetTimeframe;
    }

    public void setTargetTimeframe(String targetTimeframe) {
        this.targetTimeframe = targetTimeframe;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getStatusChangedAt() {
        return statusChangedAt;
    }

    public void setStatusChangedAt(Instant statusChangedAt) {
        this.statusChangedAt = statusChangedAt;
    }
}
