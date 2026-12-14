package vn.timpte.backend.testattempts.controller;

import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.testattempts.dto.PublicReport;
import vn.timpte.backend.testattempts.dto.ReportAnswers;
import vn.timpte.backend.testattempts.service.PlacementTestService;

/** The result report sent to the learner (BR-30): the link carries the report token, no login. */
@RestController
@RequestMapping("/v1/public/test-reports")
public class PublicTestReportController {

    private final PlacementTestService service;

    public PublicTestReportController(PlacementTestService service) {
        this.service = service;
    }

    @GetMapping("/{token}")
    public ApiResponse<PublicReport> report(@PathVariable String token) {
        return ApiResponse.ok(service.report(token));
    }

    @GetMapping("/{token}/answers")
    public ApiResponse<ReportAnswers> answers(@PathVariable String token, @RequestParam(required = false) String skill) {
        return ApiResponse.ok(service.reportAnswers(token, skill));
    }

    @GetMapping("/{token}/recordings/{questionId}")
    public ResponseEntity<Resource> recording(@PathVariable String token, @PathVariable String questionId) {
        return service.reportRecording(token, questionId);
    }
}
