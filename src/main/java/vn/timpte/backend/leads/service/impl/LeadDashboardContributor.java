package vn.timpte.backend.leads.service.impl;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import vn.timpte.backend.admin.service.DashboardContributor;
import vn.timpte.backend.leads.dto.LeadStats;
import vn.timpte.backend.leads.service.LeadService;

/** The leads' part of GET /v1/admin/dashboard and of the navigation badges ({@code newLeadCount}). */
@Component
public class LeadDashboardContributor implements DashboardContributor {

    private final LeadService leads;

    public LeadDashboardContributor(LeadService leads) {
        this.leads = leads;
    }

    @Override
    public Map<String, Object> dashboard(Instant weekStart, Instant previousWeekStart) {
        LeadStats stats = leads.stats(weekStart, previousWeekStart);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("newLeadCount", stats.newLeadCount());
        out.put("weeklyLeadCount", stats.weeklyLeadCount());
        out.put("weeklyLeadChangeRate", stats.weeklyLeadChangeRate());
        out.put("leadStatusBreakdown", stats.leadStatusBreakdown());
        out.put("recentLeads", stats.recentLeads());
        return out;
    }

    @Override
    public Map<String, Object> badges(Instant weekStart, Instant previousWeekStart) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("newLeadCount", leads.stats(weekStart, previousWeekStart).newLeadCount());
        return out;
    }
}
