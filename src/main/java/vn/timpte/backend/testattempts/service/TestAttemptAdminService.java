package vn.timpte.backend.testattempts.service;

import java.util.Map;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.common.response.PageResult;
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

/**
 * The admin side of the placement test (ADMIN_SPEC.md §6.4–6.7, FN-04, UC-05, UC-06, state
 * machine 7.3): the admin lists attempts, grades them by rubric (machine levels for Write From
 * Dictation and Reading are filled in), picks up to 3 courses from the recommendation table,
 * exports the report (a link with an unguessable token) and records that it was sent.
 */
public interface TestAttemptAdminService {

    /**
     * Filters {@code gradingStatus} (ABANDONED included) and {@code keyword} (name, phone, code);
     * sort by any row field (default createdAt:desc); {@code meta.gradingStatusCounts} counts the
     * keyword's matches per grading status (BR-22, BR-31).
     */
    PageResult<AttemptListRow> list(Map<String, String> params);

    /** The grading page: answers, automatic scores, the evaluation (or its draft) and report links. */
    AttemptDetail get(String id, RequestOrigin origin);

    /** BR-27 for a level chosen in the form ({@code overallLevel} 1–4, else none). */
    Recommendations recommendations(String id, String overallLevel);

    /** The learner's recording of a question (Range requests supported). */
    ResponseEntity<Resource> recording(String id, String questionId);

    /**
     * BR-28: saves the grading. Only submitted attempts (409 ATTEMPT_NOT_SUBMITTED); levels 1–4
     * for the test's skills; at most 3 courses (422 TOO_MANY_COURSES), each from the courses
     * that fit the level and target, with a class mode the course offers; a course chosen
     * earlier keeps its snapshot; the roadmap is the one that fits; the fee is a VND amount.
     * §7.3: NOT_GRADED → GRADING; REPORT_SENT stays.
     */
    EvaluationSaved saveEvaluation(String id, ObjectNode body, String actorId);

    /**
     * BR-29: generates the report link once every skill and the overall level are graded
     * (422 EVALUATION_INCOMPLETE) and at least one course is chosen (422
     * COURSE_RECOMMENDATION_REQUIRED). The token is kept when it already exists.
     */
    ReportGenerated generateReport(String id, String actorId, RequestOrigin origin);

    /** Records that the report was sent: needs a generated report (409 REPORT_NOT_GENERATED). */
    ReportSent markSent(String id, String actorId);

    /** The sales follow-up of a submitted attempt (null clears it). */
    ResultStatusChanged setResultStatus(String id, ObjectNode body, String actorId);

    /** BR-92: soft delete. */
    AttemptDeleted delete(String id, String actorId);

    /** Soft-deletes the given ids (missing ones are skipped); undo within the ticket's time (BR-93). */
    BulkDeleteResult bulkDelete(ObjectNode body, String actorId);

    /** BR-95: CSV of the given ids, or of the list filter (keyword, gradingStatus), newest first. */
    ResponseEntity<byte[]> export(ObjectNode body);
}
