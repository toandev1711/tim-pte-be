package vn.timpte.backend.undo.service;

import java.util.List;
import vn.timpte.backend.undo.dto.UndoResult;
import vn.timpte.backend.undo.dto.UndoSnapshot;
import vn.timpte.backend.undo.dto.UndoTicket;

/**
 * BR-93: keeps the previous value of the changed fields of each record; {@code undo} within
 * 30 s (the admin offers 7 s) restores exactly those values. Expired: 410 UNDO_EXPIRED.
 */
public interface UndoService {

    UndoTicket remember(String entityType, List<UndoSnapshot> snapshots);

    UndoResult undo(String token, String actorId);
}
