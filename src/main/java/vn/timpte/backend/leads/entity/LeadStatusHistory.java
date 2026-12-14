package vn.timpte.backend.leads.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import vn.timpte.backend.common.persistence.BaseEntity;

/** One status change of a lead (§7.1): written by every status change, single or bulk. */
@Entity
@Table(name = "lead_status_histories", indexes = @Index(name = "idx_lead_status_histories_lead", columnList = "leadId"))
public class LeadStatusHistory extends BaseEntity {

    @Column(length = 64)
    private String leadId;

    @Column(length = 32)
    private String fromStatus;

    @Column(length = 32)
    private String toStatus;

    @Column(length = 64)
    private String changedBy;

    private Instant changedAt;

    public String getLeadId() {
        return leadId;
    }

    public void setLeadId(String leadId) {
        this.leadId = leadId;
    }

    public String getFromStatus() {
        return fromStatus;
    }

    public void setFromStatus(String fromStatus) {
        this.fromStatus = fromStatus;
    }

    public String getToStatus() {
        return toStatus;
    }

    public void setToStatus(String toStatus) {
        this.toStatus = toStatus;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(String changedBy) {
        this.changedBy = changedBy;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(Instant changedAt) {
        this.changedAt = changedAt;
    }
}
