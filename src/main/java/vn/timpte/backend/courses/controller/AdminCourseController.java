package vn.timpte.backend.courses.controller;

import java.util.List;
import java.util.Map;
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
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.common.util.Csv;
import vn.timpte.backend.common.util.LooseJson;
import vn.timpte.backend.courses.dto.BulkVisibilityResponse;
import vn.timpte.backend.courses.dto.CourseDeletedResponse;
import vn.timpte.backend.courses.dto.CourseResponse;
import vn.timpte.backend.courses.service.CourseService;
import vn.timpte.backend.security.CurrentUser;

/** Courses of the admin (FN-11, FN-12). */
@RestController
@RequestMapping("/v1/admin/courses")
public class AdminCourseController {

    private static final List<String> CSV_HEADER = List.of("Khóa học", "Nhóm", "Đầu vào", "Đầu ra", "Thời lượng");

    private final CourseService courseService;

    public AdminCourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping
    public ApiResponse<List<CourseResponse>> list(@RequestParam Map<String, String> params) {
        return ApiResponse.page(courseService.list(params));
    }

    @GetMapping("/{id}")
    public ApiResponse<CourseResponse> get(@PathVariable String id) {
        return ApiResponse.ok(courseService.get(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CourseResponse>> create(@RequestBody(required = false) JsonNode body) {
        JsonNode fields = LooseJson.object(body);
        return ResponseEntity.status(201).body(ApiResponse.ok(courseService.create(fields, CurrentUser.get().id())));
    }

    @PutMapping("/{id}")
    public ApiResponse<CourseResponse> update(@PathVariable String id, @RequestBody(required = false) JsonNode body) {
        JsonNode fields = LooseJson.object(body);
        return ApiResponse.ok(courseService.update(id, fields, CurrentUser.get().id()));
    }

    @PatchMapping("/{id}/visibility")
    public ApiResponse<CourseResponse> setVisibility(@PathVariable String id, @RequestBody(required = false) JsonNode body) {
        JsonNode fields = LooseJson.object(body);
        return ApiResponse.ok(courseService.setVisibility(id, fields, CurrentUser.get().id()));
    }

    @PostMapping("/bulk-visibility")
    public ApiResponse<BulkVisibilityResponse> bulkVisibility(@RequestBody(required = false) JsonNode body) {
        JsonNode fields = LooseJson.object(body);
        return ApiResponse.ok(courseService.bulkVisibility(fields, CurrentUser.get().id()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<CourseDeletedResponse> delete(@PathVariable String id) {
        return ApiResponse.ok(courseService.delete(id, CurrentUser.get().id()));
    }

    /** BR-95: CSV of the given ids, or of every course of {@code filter}. */
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestBody(required = false) JsonNode body) {
        return Csv.download("khoa-hoc.csv", CSV_HEADER, courseService.exportRows(LooseJson.object(body)));
    }
}
