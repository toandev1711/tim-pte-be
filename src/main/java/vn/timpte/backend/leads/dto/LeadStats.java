package vn.timpte.backend.leads.dto;

import java.util.List;

/**
 * The leads' numbers of the overview (FN-02) and the navigation badge: new leads, leads of this
 * week and the change from last week (null without leads last week), the breakdown per status and
 * the 5 newest leads.
 */
public record LeadStats(long newLeadCount, long weeklyLeadCount, Number weeklyLeadChangeRate, List<LeadStatusCount> leadStatusBreakdown,
                        List<LeadResponse> recentLeads) {
}
