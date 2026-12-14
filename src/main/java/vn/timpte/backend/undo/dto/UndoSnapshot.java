package vn.timpte.backend.undo.dto;

import java.util.Map;

/** The previous values of the fields an action changed on one record. */
public record UndoSnapshot(String id, Map<String, Object> values) {
}
