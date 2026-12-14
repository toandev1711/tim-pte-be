package vn.timpte.backend.undo.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.security.CurrentUser;
import vn.timpte.backend.undo.dto.UndoRequest;
import vn.timpte.backend.undo.dto.UndoResult;
import vn.timpte.backend.undo.service.UndoService;

@RestController
public class UndoController {

    private final UndoService undoService;

    public UndoController(UndoService undoService) {
        this.undoService = undoService;
    }

    @PostMapping("/v1/admin/undo")
    public ApiResponse<UndoResult> undo(@RequestBody(required = false) UndoRequest request) {
        return ApiResponse.ok(undoService.undo(request == null ? null : request.undoToken(), CurrentUser.get().id()), "Đã hoàn tác");
    }
}
