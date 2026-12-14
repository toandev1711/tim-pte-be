package vn.timpte.backend.admin.service;

import java.time.Instant;
import java.util.Map;

/**
 * A module's part of the admin overview (FN-02): its counters for the dashboard and, if any,
 * for the navigation badges. Implemented by the leads, test-attempts and posts modules.
 */
public interface DashboardContributor {

    /** Counters merged into GET /v1/admin/dashboard. */
    Map<String, Object> dashboard(Instant weekStart, Instant previousWeekStart);

    /** Counters merged into GET /v1/admin/badges (newLeadCount, pendingTestCount). */
    default Map<String, Object> badges(Instant weekStart, Instant previousWeekStart) {
        return Map.of();
    }
}
