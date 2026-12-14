package vn.timpte.backend.testattempts.dto;

import java.util.List;

/** GET /v1/public/test-reports/:token/answers?skill=: the learner's answers of one skill. */
public record ReportAnswers(String attemptCode, String fullName, String testType, String skill, List<AnswerView> answers) {
}
