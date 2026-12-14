package vn.timpte.backend.casestudies.service;

import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.casestudies.dto.CaseStudyDeletedResponse;
import vn.timpte.backend.casestudies.dto.CaseStudyResponse;
import vn.timpte.backend.casestudies.dto.PublicCaseStudyResponse;
import vn.timpte.backend.common.response.PageResult;

/**
 * Case studies (ADMIN_SPEC.md §6.13, FN-14, BR-80 → BR-83, state machine 7.6). Sections 01 → 07
 * are stored; 08 (other stories) and 09 (CTA) are automatic.
 */
public interface CaseStudyService {

    /**
     * Admin list: {@code keyword} in the student's name and headline, {@code displayStatus}
     * (BR-83), paging and {@code sort} (default createdAt:desc); meta adds {@code statusCounts}.
     */
    PageResult<CaseStudyResponse> list(Map<String, String> params);

    /** 404 CASE_STUDY_NOT_FOUND when missing or deleted. */
    CaseStudyResponse get(String id);

    /** BR-80 and the field rules; a new story is always a DRAFT. */
    CaseStudyResponse create(JsonNode body, String actorId);

    /**
     * BR-80; {@code status} DRAFT ("Lưu nháp") unpublishes, any other value keeps the current
     * status (7.6). Slug and publishedAt never change here.
     */
    CaseStudyResponse update(String id, JsonNode body, String actorId);

    /** BR-81: 422 CASE_STUDY_NOT_ELIGIBLE unless verified and consented; publishedAt is kept once set. */
    CaseStudyResponse publish(String id, String actorId);

    /** Soft delete (BR-92). */
    CaseStudyDeletedResponse delete(String id, String actorId);

    /** BR-95: rows of the CSV (student, headline, course, scores, display status). */
    List<List<?>> exportRows(JsonNode body);

    /**
     * Published stories (BR-83: published, verified and consented): {@code studyPurpose},
     * {@code isFeatured=true}, {@code excludeId}, {@code courseId}; sort default publishedAt:desc.
     */
    PageResult<PublicCaseStudyResponse> publicList(Map<String, String> params);

    /** A published story by slug or id; 404 CASE_STUDY_NOT_FOUND otherwise. */
    PublicCaseStudyResponse publicGet(String key);

    /** Live stories linked to a course (BR-62, used before deleting a course). */
    long countLiveByCourseId(String courseId);
}
