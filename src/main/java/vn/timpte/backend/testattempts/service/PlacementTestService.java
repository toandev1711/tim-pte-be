package vn.timpte.backend.testattempts.service;

import java.util.List;
import java.util.function.Supplier;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.testattempts.dto.AnswerSaved;
import vn.timpte.backend.testattempts.dto.AnswerUpload;
import vn.timpte.backend.testattempts.dto.AttemptCreated;
import vn.timpte.backend.testattempts.dto.GuestAttemptView;
import vn.timpte.backend.testattempts.dto.PublicQuestionView;
import vn.timpte.backend.testattempts.dto.PublicReport;
import vn.timpte.backend.testattempts.dto.ReportAnswers;

/**
 * The learner's side of the placement test (UC-04, state machine 7.2, BR-20 → BR-35). The site
 * creates an attempt once the learner gives a name, a phone number and consent (BR-20), then
 * patches it, saves one answer per question and submits it, always with the
 * {@code X-Attempt-Token} it received on creation (stored only as a SHA-256 hash, compared in
 * constant time; a wrong token answers 404 like a missing attempt). The report is read with the
 * token of its link.
 */
public interface PlacementTestService {

    /**
     * BR-20: full name (at most 100 characters) and a 10-digit phone number starting with 0
     * are required, then consent (422 CONSENT_REQUIRED). Returns the access token once.
     */
    AttemptCreated create(ObjectNode body);

    /** The active questions of the attempt's test, in section order (409 when no test is chosen). */
    List<PublicQuestionView> questions(String id, String accessToken);

    /**
     * BR-21: after submitting only the needs form and the result channel change. The test type
     * cannot change once an answer exists. BR-34: questions 1–3 of the needs form are required.
     * BR-35: Gmail needs a valid address.
     */
    GuestAttemptView update(String id, String accessToken, ObjectNode body);

    /**
     * Saves the answer to one question of the attempt's test (one per question, replaced on
     * every save). BR-33: Write From Dictation listens are limited per test. Read Aloud and
     * Repeat Sentence may carry the recording ({@code body} is read only after the attempt and
     * question checks, like the original).
     */
    AnswerSaved saveAnswer(String id, String accessToken, String questionId, Supplier<AnswerUpload> body);

    /** INFO / IN_PROGRESS → SUBMITTED (grading NOT_GRADED). */
    GuestAttemptView submit(String id, String accessToken);

    /** BR-30: the report of a link token (404 REPORT_NOT_FOUND). */
    PublicReport report(String token);

    /** The learner's answers of one skill of the report (422 for a skill outside the test). */
    ReportAnswers reportAnswers(String token, String skill);

    ResponseEntity<Resource> reportRecording(String token, String questionId);
}
