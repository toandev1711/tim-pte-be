package vn.timpte.backend.courses.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.courses.dto.PublicCourseListResponse;
import vn.timpte.backend.courses.dto.PublicCourseResponse;
import vn.timpte.backend.courses.service.CourseService;

/** Visible courses for the website (no tuition fee, BR-60). */
@RestController
@RequestMapping("/v1/public/courses")
public class PublicCourseController {

    private final CourseService courseService;

    public PublicCourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    /** {@code data} is {@code { data: [...] }}: the whole list, as the original API returned it (no paging). */
    @GetMapping
    public ApiResponse<PublicCourseListResponse> list(@RequestParam Map<String, String> params) {
        return ApiResponse.ok(courseService.publicList(params));
    }

    @GetMapping("/{key}")
    public ApiResponse<PublicCourseResponse> get(@PathVariable String key) {
        return ApiResponse.ok(courseService.publicGet(key));
    }
}
