package vn.timpte.backend.audit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.Length;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.persistence.JsonNodeConverter;

/** BR-96: one entry per write, with the record before and after. */
@Entity
@Table(name = "audit_logs", indexes = @Index(name = "idx_audit_entity", columnList = "entityType, entityId"))
public class AuditLog {

    @Id
    @Column(length = 64)
    private String id;

    @Column(length = 64)
    private String actorId;

    @Column(length = 32)
    private String action;

    @Column(length = 64)
    private String entityType;

    @Column(length = 64)
    private String entityId;

    @Column(length = Length.LONG32)
    @Convert(converter = JsonNodeConverter.class)
    private JsonNode beforeValue;

    @Column(length = Length.LONG32)
    @Convert(converter = JsonNodeConverter.class)
    private JsonNode afterValue;

    private Instant createdAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getActorId() {
        return actorId;
    }

    public void setActorId(String actorId) {
        this.actorId = actorId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
    }

    public JsonNode getBeforeValue() {
        return beforeValue;
    }

    public void setBeforeValue(JsonNode beforeValue) {
        this.beforeValue = beforeValue;
    }

    public JsonNode getAfterValue() {
        return afterValue;
    }

    public void setAfterValue(JsonNode afterValue) {
        this.afterValue = afterValue;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
