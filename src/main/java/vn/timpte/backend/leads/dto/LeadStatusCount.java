package vn.timpte.backend.leads.dto;

/** One status of the overview breakdown: count and share of all live leads (3 decimals). */
public record LeadStatusCount(String status, long count, Number rate) {
}
