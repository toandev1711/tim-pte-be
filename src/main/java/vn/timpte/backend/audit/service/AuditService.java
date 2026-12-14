package vn.timpte.backend.audit.service;

/**
 * BR-96: records who changed what. {@code before} / {@code after} are any objects (usually the
 * admin view of the record), stored as JSON; null for a creation or a deletion side.
 */
public interface AuditService {

    void record(String actorId, String action, String entityType, String entityId, Object before, Object after);
}
