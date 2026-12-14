package vn.timpte.backend.undo.dto;

import java.util.List;

public record UndoResult(List<String> restoredIds) {
}
