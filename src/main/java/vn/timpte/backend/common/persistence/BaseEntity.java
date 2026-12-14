package vn.timpte.backend.common.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import java.time.Instant;

/**
 * Columns every record has (BR-92, BR-96): the id (a UUID, or the seed data's own id such as
 * "pte-academic"), who created / last changed it and when, and {@code deletedAt} for soft delete.
 * Services set these through {@code EntityAudit}; a record with {@code deletedAt} is hidden
 * everywhere but stays in the table.
 */
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @Column(length = 64)
    private String id;

    private Instant createdAt;

    @Column(length = 64)
    private String createdBy;

    private Instant updatedAt;

    @Column(length = 64)
    private String updatedBy;

    private Instant deletedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(Instant deletedAt) {
        this.deletedAt = deletedAt;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }
}
