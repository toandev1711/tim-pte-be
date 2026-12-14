package vn.timpte.backend.leads.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.common.util.Csv;
import vn.timpte.backend.common.util.LooseJson;
import vn.timpte.backend.leads.dto.LeadBulkResponse;
import vn.timpte.backend.leads.dto.LeadDeletedResponse;
import vn.timpte.backend.leads.dto.LeadResponse;
import vn.timpte.backend.leads.service.LeadService;
import vn.timpte.backend.security.CurrentUser;

/** Khách đăng ký of the admin (FN-03). */
@RestController
@RequestMapping("/v1/admin/leads")
public class AdminLeadController {

    private static final List<String> CSV_HEADER = List.of("Họ tên", "SĐT", "Chương trình", "Trạng thái", "Ngày gửi");

    private final LeadService leadService;

    public AdminLeadController(LeadService leadService) {
        this.leadService = leadService;
    }

    @GetMapping
    public ApiResponse<List<LeadResponse>> list(@RequestParam Map<String, String> params) {
        return ApiResponse.page(leadService.list(params));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<LeadResponse> changeStatus(@PathVariable String id, @RequestBody(required = false) JsonNode body) {
        JsonNode fields = LooseJson.object(body);
        return ApiResponse.ok(leadService.changeStatus(id, fields, CurrentUser.get().id()));
    }

    @PostMapping("/bulk-status")
    public ApiResponse<LeadBulkResponse> bulkStatus(@RequestBody(required = false) JsonNode body) {
        JsonNode fields = LooseJson.object(body);
        return ApiResponse.ok(leadService.bulkStatus(fields, CurrentUser.get().id()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<LeadDeletedResponse> delete(@PathVariable String id) {
        return ApiResponse.ok(leadService.delete(id, CurrentUser.get().id()));
    }

    @PostMapping("/bulk-delete")
    public ApiResponse<LeadBulkResponse> bulkDelete(@RequestBody(required = false) JsonNode body) {
        JsonNode fields = LooseJson.object(body);
        return ApiResponse.ok(leadService.bulkDelete(fields, CurrentUser.get().id()));
    }

    /** BR-95: CSV of the given ids, or of every lead of {@code filter} (newest first). */
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestBody(required = false) JsonNode body) {
        return Csv.download("khach-dang-ky.csv", CSV_HEADER, leadService.exportRows(LooseJson.object(body)));
    }
}
