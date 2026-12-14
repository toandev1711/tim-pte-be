package vn.timpte.backend.testattempts.dto;

/** POST /mark-sent. */
public record ReportSent(String gradingStatus, String reportSentAt, String resultChannel) {
}
