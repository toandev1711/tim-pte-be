package vn.timpte.backend.testattempts.dto;

import java.util.List;

/** POST /bulk-delete: what was deleted, what was not found, and the undo ticket (BR-93). */
public record BulkDeleteResult(List<String> affectedIds, List<String> skippedIds, String undoToken, String undoExpiresAt) {
}
