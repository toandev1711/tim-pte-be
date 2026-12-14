package vn.timpte.backend.testattempts.dto;

/** POST /report: the report link (BR-29, BR-30). */
public record ReportGenerated(String reportToken, String reportUrl, String reportPdfUrl, String reportGeneratedAt, String gradingStatus) {
}
