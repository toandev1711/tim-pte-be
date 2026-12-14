package vn.timpte.backend.undo.service;

import java.util.Map;

/**
 * Puts back the previous field values of one kind of record. Each module that offers undo
 * registers one (a Spring bean) for its {@link #entityType()}.
 */
public interface UndoHandler {

    /** The name used when the snapshot was taken, e.g. "leads". */
    String entityType();

    /**
     * Restores {@code values} (field name → previous value, as given to the snapshot) on record
     * {@code id}, audit included. Returns false when the record no longer exists.
     */
    boolean restore(String id, Map<String, Object> values, String actorId);
}
