package vn.timpte.backend.courses.service;

import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.response.PageResult;
import vn.timpte.backend.courses.dto.BulkVisibilityResponse;
import vn.timpte.backend.courses.dto.CourseDeletedResponse;
import vn.timpte.backend.courses.dto.CourseResponse;
import vn.timpte.backend.courses.dto.PublicCourseListResponse;
import vn.timpte.backend.courses.dto.PublicCourseResponse;

/**
 * Courses (ADMIN_SPEC.md §6.11, FN-11, FN-12, BR-60 → BR-64). {@code tuitionFee} only ever leaves
 * through the admin API (BR-60).
 */
public interface CourseService {

    /**
     * Admin list: {@code courseGroup} (default PTE, ALL for every group), {@code keyword} in the
     * name, paging and {@code sort} (default sortOrder:asc); meta adds {@code groupCounts}.
     */
    PageResult<CourseResponse> list(Map<String, String> params);

    /** 404 COURSE_NOT_FOUND when missing or deleted. */
    CourseResponse get(String id);

    /** BR-64 (+ BR-61): validates and creates; the slug comes from the name (BR-46). */
    CourseResponse create(JsonNode body, String actorId);

    /** BR-64 (+ BR-61): replaces the editable fields; the slug never changes. */
    CourseResponse update(String id, JsonNode body, String actorId);

    /** Hides or shows one course ({@code isHidden}). */
    CourseResponse setVisibility(String id, JsonNode body, String actorId);

    /** BR-93: hides or shows several courses, with an undo ticket. */
    BulkVisibilityResponse bulkVisibility(JsonNode body, String actorId);

    /** BR-62: 409 COURSE_IN_USE while a live case study or featured student points at it; else soft delete. */
    CourseDeletedResponse delete(String id, String actorId);

    /** BR-95: rows of the CSV (name, group, entry, exit, duration) of {@code ids} or of {@code filter}. */
    List<List<?>> exportRows(JsonNode body);

    /** Visible courses in the admin's order, optionally of one {@code programLine} / {@code courseGroup}. */
    PublicCourseListResponse publicList(Map<String, String> params);

    /** A visible course by slug or id; 404 COURSE_NOT_FOUND otherwise. */
    PublicCourseResponse publicGet(String key);
}
