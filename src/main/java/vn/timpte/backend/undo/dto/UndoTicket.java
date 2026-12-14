package vn.timpte.backend.undo.dto;

/** What a reversible action returns (BR-93): the token for POST /undo and until when the admin offers it. */
public record UndoTicket(String undoToken, String undoExpiresAt) {
}
