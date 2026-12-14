package vn.timpte.backend.leads.dto;

/** A lead as the admin API returns it (every stored field). */
public record LeadResponse(
        String id,
        String fullName,
        String phoneNumber,
        String programName,
        String programId,
        String goal,
        String targetTimeframe,
        String source,
        String status,
        String statusChangedAt,
        String createdAt,
        String createdBy,
        String updatedAt,
        String updatedBy,
        String deletedAt) {
}
