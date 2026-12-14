package vn.timpte.backend.leads.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.response.PageResult;
import vn.timpte.backend.leads.dto.LeadBulkResponse;
import vn.timpte.backend.leads.dto.LeadCreatedResponse;
import vn.timpte.backend.leads.dto.LeadDeletedResponse;
import vn.timpte.backend.leads.dto.LeadResponse;
import vn.timpte.backend.leads.dto.LeadStats;

/**
 * Consultation requests (ADMIN_SPEC.md §6.3, FN-03, UC-02, UC-03). The site creates them; the
 * admin lists them, changes their status (any status to any other, §7.1), deletes and exports
 * them. Every status change adds a row to the status history.
 */
public interface LeadService {

    /**
     * BR-01, BR-02: a lead from a form of the website (status NEW). Required: fullName, phoneNumber
     * (10 digits starting with 0, spaces ignored), programName, goal. {@code programId} is kept only
     * when it names a live course; {@code targetTimeframe} defaults to UNDECIDED (no OVER_6_MONTHS, OQ-04).
     */
    LeadCreatedResponse create(JsonNode body);

    /**
     * Admin list: {@code status}, {@code keyword} in name, phone, goal and source, paging and
     * {@code sort} (default createdAt:desc); meta adds {@code statusCounts} of the keyword's matches.
     */
    PageResult<LeadResponse> list(Map<String, String> params);

    /** §7.1: any status to any other; same status = no change. Writes a history row. */
    LeadResponse changeStatus(String id, JsonNode body, String actorId);

    /** BR-93: CALLED, TEST_BOOKED or ENROLLED for several leads, with an undo ticket. */
    LeadBulkResponse bulkStatus(JsonNode body, String actorId);

    /** Soft delete (BR-92). */
    LeadDeletedResponse delete(String id, String actorId);

    /** BR-93: soft delete of several leads, with an undo ticket. */
    LeadBulkResponse bulkDelete(JsonNode body, String actorId);

    /** BR-95: rows of the CSV (name, phone, program, status, sent at in Vietnam time). */
    List<List<?>> exportRows(JsonNode body);

    /** Numbers for the overview (FN-02) and the navigation badge. */
    LeadStats stats(Instant weekStart, Instant previousWeekStart);
}
