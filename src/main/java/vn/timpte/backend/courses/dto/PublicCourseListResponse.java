package vn.timpte.backend.courses.dto;

import java.util.List;

/** GET /v1/public/courses: {@code { data: [...] }} (the whole list, no paging). */
public record PublicCourseListResponse(List<PublicCourseResponse> data) {
}
