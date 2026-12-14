package vn.timpte.backend.leads.dto;

/** Answer of POST /v1/public/leads: only what the website needs. */
public record LeadCreatedResponse(String id, String status, String createdAt) {
}
