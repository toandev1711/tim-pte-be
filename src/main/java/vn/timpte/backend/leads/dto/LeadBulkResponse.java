package vn.timpte.backend.leads.dto;

import java.util.List;

/** Result of a bulk action on leads, with its undo ticket (BR-93). */
public record LeadBulkResponse(List<String> affectedIds, List<String> skippedIds, String undoToken, String undoExpiresAt) {
}
