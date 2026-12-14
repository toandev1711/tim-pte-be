package vn.timpte.backend.casestudies.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.casestudies.dto.CaseStudyDeletedResponse;
import vn.timpte.backend.casestudies.dto.CaseStudyResponse;
import vn.timpte.backend.casestudies.service.CaseStudyService;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.common.util.Csv;
import vn.timpte.backend.common.util.LooseJson;
import vn.timpte.backend.security.CurrentUser;

/** Learners' stories of the admin (FN-14). */
@RestController
@RequestMapping("/v1/admin/case-studies")
public class AdminCaseStudyController {

    private static final List<String> CSV_HEADER = List.of("Học viên", "Tiêu đề", "Khóa học", "Điểm", "Trạng thái");

    private final CaseStudyService caseStudyService;

    public AdminCaseStudyController(CaseStudyService caseStudyService) {
        this.caseStudyService = caseStudyService;
    }

    @GetMapping
    public ApiResponse<List<CaseStudyResponse>> list(@RequestParam Map<String, String> params) {
        return ApiResponse.page(caseStudyService.list(params));
    }

    @GetMapping("/{id}")
    public ApiResponse<CaseStudyResponse> get(@PathVariable String id) {
        return ApiResponse.ok(caseStudyService.get(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CaseStudyResponse>> create(@RequestBody(required = false) JsonNode body) {
        JsonNode fields = LooseJson.object(body);
        return ResponseEntity.status(201).body(ApiResponse.ok(caseStudyService.create(fields, CurrentUser.get().id())));
    }

    @PutMapping("/{id}")
    public ApiResponse<CaseStudyResponse> update(@PathVariable String id, @RequestBody(required = false) JsonNode body) {
        JsonNode fields = LooseJson.object(body);
        return ApiResponse.ok(caseStudyService.update(id, fields, CurrentUser.get().id()));
    }

    @PostMapping("/{id}/publish")
    public ApiResponse<CaseStudyResponse> publish(@PathVariable String id, @RequestBody(required = false) JsonNode body) {
        LooseJson.object(body);
        return ApiResponse.ok(caseStudyService.publish(id, CurrentUser.get().id()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<CaseStudyDeletedResponse> delete(@PathVariable String id) {
        return ApiResponse.ok(caseStudyService.delete(id, CurrentUser.get().id()));
    }

    /** BR-95: CSV of the given ids, or of every story of {@code filter}. */
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestBody(required = false) JsonNode body) {
        return Csv.download("cau-chuyen-hoc-vien.csv", CSV_HEADER, caseStudyService.exportRows(LooseJson.object(body)));
    }
}
