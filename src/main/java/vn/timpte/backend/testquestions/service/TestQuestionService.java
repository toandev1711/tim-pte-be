package vn.timpte.backend.testquestions.service;

import java.util.List;
import java.util.Map;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.common.response.PageResult;
import vn.timpte.backend.testquestions.dto.TestQuestionAdminResponse;
import vn.timpte.backend.testquestions.dto.TestQuestionPublicResponse;

/**
 * Question bank of the placement test (ADMIN_SPEC.md §6.7, FN-05 [GIẢ ĐỊNH]). A question someone
 * already answered is never edited in place: the admin creates a new one and switches the old
 * one off, so earlier attempts keep the question they saw.
 */
public interface TestQuestionService {

    /**
     * Admin list: filters {@code testType}, {@code section}, {@code isActive} (true / false) and
     * {@code keyword} (code + content), always in section order then {@code sortOrder};
     * {@code meta.sectionCounts} = active questions per test type and section next to the
     * brief's numbers.
     */
    PageResult<TestQuestionAdminResponse> list(Map<String, String> params);

    /** 404 TEST_QUESTION_NOT_FOUND for a missing or deleted question. */
    TestQuestionAdminResponse get(String id);

    /**
     * Creates a question. Rules: section required; at least one test type; Reading and Writing
     * are only part of PTE 43+; content required; Reading needs 4 options and the correct one;
     * the audio URL is kept only for Repeat Sentence and Write From Dictation; the code (at most
     * 20 characters) defaults to the next free "RA1", "RS2"… and must not be taken; sortOrder
     * defaults to the end of its section.
     */
    TestQuestionAdminResponse create(ObjectNode body, String actorId);

    /**
     * Replaces a question (same rules as {@link #create}). 409 QUESTION_IN_USE when the question
     * already has answers and a field that changes what learners see or how the answer is
     * marked (section, testTypes, content, options, correctOptionIndex, audioUrl) changes.
     */
    TestQuestionAdminResponse update(String id, ObjectNode body, String actorId);

    /** Active questions (of {@code testType} when given), in section order, for the website. */
    List<TestQuestionPublicResponse> publicList(String testType);
}
