package vn.timpte.backend.common.persistence;

import java.time.Instant;
import java.util.UUID;

/** Audit fields of a record being created or changed (BR-96). */
public final class EntityAudit {

    private EntityAudit() {
    }

    /** A new record: a fresh UUID unless it already has an id, creation and change stamps. */
    public static <T extends BaseEntity> T created(T entity, String actorId, Instant at) {
        if (entity.getId() == null || entity.getId().isBlank()) entity.setId(UUID.randomUUID().toString());
        entity.setCreatedAt(at);
        entity.setCreatedBy(actorId);
        entity.setUpdatedAt(at);
        entity.setUpdatedBy(actorId);
        entity.setDeletedAt(null);
        return entity;
    }

    public static <T extends BaseEntity> T touched(T entity, String actorId, Instant at) {
        entity.setUpdatedAt(at);
        entity.setUpdatedBy(actorId);
        return entity;
    }

    public static <T extends BaseEntity> T softDeleted(T entity, String actorId, Instant at) {
        entity.setDeletedAt(at);
        return touched(entity, actorId, at);
    }
}
