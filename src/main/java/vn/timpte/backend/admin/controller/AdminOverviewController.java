package vn.timpte.backend.admin.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.timpte.backend.admin.service.AdminOverviewService;
import vn.timpte.backend.common.response.ApiResponse;

@RestController
@RequestMapping("/v1/admin")
public class AdminOverviewController {

    private final AdminOverviewService overview;

    public AdminOverviewController(AdminOverviewService overview) {
        this.overview = overview;
    }

    @GetMapping("/lookups")
    public ApiResponse<Map<String, Object>> lookups() {
        return ApiResponse.ok(overview.lookups());
    }

    /** FN-02: navigation badges, refetched after actions that change them. */
    @GetMapping("/badges")
    public ApiResponse<Map<String, Object>> badges() {
        return ApiResponse.ok(overview.badges());
    }

    /** FN-02 without the event blocks (events are outside this build, see docs/ADMIN.md). */
    @GetMapping("/dashboard")
    public ApiResponse<Map<String, Object>> dashboard() {
        return ApiResponse.ok(overview.dashboard());
    }
}
