package vn.timpte.backend.testattempts.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.util.JsCoercion;

/** One row of the admin list and of the CSV export (BR-22, BR-31). */
public record AttemptListRow(
        String id,
        String attemptCode,
        String createdAt,
        String fullName,
        String phoneNumber,
        String status,
        String testType,
        String targetGroup,
        JsonNode targetScore,
        String submittedAt,
        String gradingStatus,
        String resultStatus,
        String reportGeneratedAt,
        String resultDueAt,
        Long hoursRemaining,
        @JsonProperty("isOverdue") boolean isOverdue) {

    /** The value of {@code field} for {@code sort=field:dir} (null for an unknown field). */
    public Object sortValue(String field) {
        return switch (field) {
            case "id" -> id;
            case "attemptCode" -> attemptCode;
            case "createdAt" -> createdAt;
            case "fullName" -> fullName;
            case "phoneNumber" -> phoneNumber;
            case "status" -> status;
            case "testType" -> testType;
            case "targetGroup" -> targetGroup;
            case "targetScore" -> JsCoercion.plain(targetScore);
            case "submittedAt" -> submittedAt;
            case "gradingStatus" -> gradingStatus;
            case "resultStatus" -> resultStatus;
            case "reportGeneratedAt" -> reportGeneratedAt;
            case "resultDueAt" -> resultDueAt;
            case "hoursRemaining" -> hoursRemaining;
            case "isOverdue" -> isOverdue;
            default -> null;
        };
    }
}
