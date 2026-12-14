package vn.timpte.backend.testquestions.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.common.util.JsCoercion;
import vn.timpte.backend.security.CurrentUser;
import vn.timpte.backend.testquestions.dto.TestQuestionAdminResponse;
import vn.timpte.backend.testquestions.service.TestQuestionService;

/** The question bank in the admin (FN-05). */
@RestController
@RequestMapping("/v1/admin/test-questions")
public class AdminTestQuestionController {

    private final TestQuestionService service;

    public AdminTestQuestionController(TestQuestionService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<List<TestQuestionAdminResponse>> list(@RequestParam Map<String, String> params) {
        return ApiResponse.page(service.list(params));
    }

    @GetMapping("/{id}")
    public ApiResponse<TestQuestionAdminResponse> get(@PathVariable String id) {
        return ApiResponse.ok(service.get(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TestQuestionAdminResponse>> create(@RequestBody(required = false) byte[] body) {
        return ResponseEntity.status(201).body(ApiResponse.ok(service.create(JsCoercion.jsonBody(body), CurrentUser.get().id())));
    }

    @PutMapping("/{id}")
    public ApiResponse<TestQuestionAdminResponse> update(@PathVariable String id, @RequestBody(required = false) byte[] body) {
        return ApiResponse.ok(service.update(id, JsCoercion.jsonBody(body), CurrentUser.get().id()));
    }
}
