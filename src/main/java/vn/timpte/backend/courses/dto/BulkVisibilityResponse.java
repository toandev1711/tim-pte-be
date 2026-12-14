package vn.timpte.backend.courses.dto;

import java.util.List;

/** Result of POST /v1/admin/courses/bulk-visibility, with its undo ticket (BR-93). */
public record BulkVisibilityResponse(List<String> affectedIds, List<String> skippedIds, String undoToken, String undoExpiresAt) {
}
