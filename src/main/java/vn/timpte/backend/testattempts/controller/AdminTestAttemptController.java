package vn.timpte.backend.testattempts.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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
import vn.timpte.backend.testattempts.dto.AttemptDeleted;
import vn.timpte.backend.testattempts.dto.AttemptDetail;
import vn.timpte.backend.testattempts.dto.AttemptListRow;
import vn.timpte.backend.testattempts.dto.BulkDeleteResult;
import vn.timpte.backend.testattempts.dto.EvaluationSaved;
import vn.timpte.backend.testattempts.dto.Recommendations;
import vn.timpte.backend.testattempts.dto.ReportGenerated;
import vn.timpte.backend.testattempts.dto.ReportSent;
import vn.timpte.backend.testattempts.dto.RequestOrigin;
import vn.timpte.backend.testattempts.dto.ResultStatusChanged;
import vn.timpte.backend.testattempts.dto.TestReference;
import vn.timpte.backend.testattempts.service.TestAttemptAdminService;
import vn.timpte.backend.testattempts.service.TestRecommendationService;

/** Placement-test attempts in the admin: list, grading, report, follow-up, delete, export. */
@RestController
@RequestMapping("/v1/admin")
public class AdminTestAttemptController {

    private final TestAttemptAdminService service;
    private final TestRecommendationService recommendations;

    public AdminTestAttemptController(TestAttemptAdminService service, TestRecommendationService recommendations) {
        this.service = service;
        this.recommendations = recommendations;
    }

    @GetMapping("/test-attempts")
    public ApiResponse<List<AttemptListRow>> list(@RequestParam Map<String, String> params) {
        return ApiResponse.page(service.list(params));
    }

    @GetMapping("/test-attempts/{id}")
    public ApiResponse<AttemptDetail> get(@PathVariable String id, HttpServletRequest request) {
        return ApiResponse.ok(service.get(id, originOf(request)));
    }

    /** The rubric and comment templates of a test type (the grading form's reference). */
    @GetMapping("/test-reference")
    public ApiResponse<TestReference> reference(@RequestParam(required = false) String testType) {
        return ApiResponse.ok(recommendations.reference(testType));
    }

    @GetMapping("/test-attempts/{id}/recommendations")
    public ApiResponse<Recommendations> recommendations(@PathVariable String id, @RequestParam(required = false) String overallLevel) {
        return ApiResponse.ok(service.recommendations(id, overallLevel));
    }

    @GetMapping("/test-attempts/{id}/recordings/{questionId}")
    public ResponseEntity<Resource> recording(@PathVariable String id, @PathVariable String questionId) {
        return service.recording(id, questionId);
    }

    @PutMapping("/test-attempts/{id}/evaluation")
    public ApiResponse<EvaluationSaved> saveEvaluation(@PathVariable String id, @RequestBody(required = false) byte[] body) {
        return ApiResponse.ok(service.saveEvaluation(id, JsCoercion.jsonBody(body), CurrentUser.get().id()));
    }

    @PostMapping("/test-attempts/{id}/report")
    public ApiResponse<ReportGenerated> generateReport(@PathVariable String id, @RequestBody(required = false) byte[] body, HttpServletRequest request) {
        JsCoercion.jsonBody(body);
        return ApiResponse.ok(service.generateReport(id, CurrentUser.get().id(), originOf(request)));
    }

    @PostMapping("/test-attempts/{id}/mark-sent")
    public ApiResponse<ReportSent> markSent(@PathVariable String id, @RequestBody(required = false) byte[] body) {
        JsCoercion.jsonBody(body);
        return ApiResponse.ok(service.markSent(id, CurrentUser.get().id()));
    }

    @PatchMapping("/test-attempts/{id}/result-status")
    public ApiResponse<ResultStatusChanged> setResultStatus(@PathVariable String id, @RequestBody(required = false) byte[] body) {
        return ApiResponse.ok(service.setResultStatus(id, JsCoercion.jsonBody(body), CurrentUser.get().id()));
    }

    @DeleteMapping("/test-attempts/{id}")
    public ApiResponse<AttemptDeleted> delete(@PathVariable String id) {
        return ApiResponse.ok(service.delete(id, CurrentUser.get().id()));
    }

    @PostMapping("/test-attempts/bulk-delete")
    public ApiResponse<BulkDeleteResult> bulkDelete(@RequestBody(required = false) byte[] body) {
        return ApiResponse.ok(service.bulkDelete(JsCoercion.jsonBody(body), CurrentUser.get().id()));
    }

    /** CSV (no envelope). */
    @PostMapping("/test-attempts/export")
    public ResponseEntity<byte[]> export(@RequestBody(required = false) byte[] body) {
        return service.export(JsCoercion.jsonBody(body));
    }

    static RequestOrigin originOf(HttpServletRequest request) {
        return new RequestOrigin(request.getHeader("X-Forwarded-Host"), request.getHeader("X-Forwarded-Proto"), request.getHeader("Origin"),
                request.getHeader("Referer"));
    }
}
