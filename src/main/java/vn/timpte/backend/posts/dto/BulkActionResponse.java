package vn.timpte.backend.posts.dto;

import java.util.List;

/** Result of a bulk action: the posts changed, the ids skipped (missing or deleted) and the undo ticket (BR-93). */
public record BulkActionResponse(List<String> affectedIds, List<String> skippedIds, String undoToken, String undoExpiresAt) {
}
