package vn.timpte.backend.testattempts.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;

/** An attempt as the grading page shows it (GET /v1/admin/test-attempts/:id). */
public record AttemptDetail(
        String id,
        String attemptCode,
        String fullName,
        String phoneNumber,
        Boolean hasConsent,
        String consentedAt,
        String createdAt,
        String status,
        String testType,
        String targetGroup,
        String deviceCheckedAt,
        String submittedAt,
        String resultDueAt,
        Long hoursRemaining,
        @JsonProperty("isOverdue") boolean isOverdue,
        String gradingStatus,
        String resultChannel,
        String resultEmail,
        JsonNode learningNeeds,
        /* BR-32 */
        JsonNode requiredSkillScore,
        List<AnswerView> answers,
        AutoScore autoScore,
        EvaluationView evaluation,
        @JsonProperty("isEvaluationSaved") boolean isEvaluationSaved,
        String reportToken,
        String reportUrl,
        String reportPdfUrl,
        Map<String, String> reportAnswersUrls,
        String reportGeneratedAt,
        String reportSentAt,
        String reportSentBy) {
}
