package vn.timpte.backend.leads.seed;

import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.leads.entity.Lead;
import vn.timpte.backend.leads.entity.LeadStatusHistory;
import vn.timpte.backend.leads.repository.LeadRepository;
import vn.timpte.backend.leads.repository.LeadStatusHistoryRepository;
import vn.timpte.backend.seed.SeedContributor;

/**
 * The demo leads and their status history (site.json), with their ids and audit fields (already
 * moved to "now" by the seeder). {@code leadFormOptions} stays site content.
 */
@Component
public class LeadSeed implements SeedContributor {

    private final LeadRepository leads;
    private final LeadStatusHistoryRepository histories;

    public LeadSeed(LeadRepository leads, LeadStatusHistoryRepository histories) {
        this.leads = leads;
        this.histories = histories;
    }

    @Override
    public Set<String> collections() {
        return Set.of("leads", "leadStatusHistories");
    }

    @Override
    public void seed(String collection, JsonNode value) {
        if ("leads".equals(collection)) seedLeads(value);
        else seedHistories(value);
    }

    private void seedLeads(JsonNode value) {
        long seq = leads.maxSeq();
        for (JsonNode item : value) {
            Lead lead = new Lead();
            lead.setId(item.path("id").asString());
            lead.setSeq(++seq);
            lead.setFullName(item.path("fullName").asString(""));
            lead.setPhoneNumber(item.path("phoneNumber").asString(""));
            lead.setProgramName(item.path("programName").asString(""));
            lead.setProgramId(item.path("programId").asString(null));
            lead.setGoal(item.path("goal").asString(""));
            lead.setTargetTimeframe(item.path("targetTimeframe").asString("UNDECIDED"));
            lead.setSource(item.path("source").asString(""));
            lead.setStatus(item.path("status").asString("NEW"));
            lead.setStatusChangedAt(Times.parse(item.path("statusChangedAt").asString(null)));
            audit(lead, item);
            leads.save(lead);
        }
    }

    private void seedHistories(JsonNode value) {
        for (JsonNode item : value) {
            LeadStatusHistory history = new LeadStatusHistory();
            history.setId(item.path("id").asString());
            history.setLeadId(item.path("leadId").asString(null));
            history.setFromStatus(item.path("fromStatus").asString(null));
            history.setToStatus(item.path("toStatus").asString(null));
            history.setChangedBy(item.path("changedBy").asString(null));
            history.setChangedAt(Times.parse(item.path("changedAt").asString(null)));
            audit(history, item);
            histories.save(history);
        }
    }

    private static void audit(vn.timpte.backend.common.persistence.BaseEntity entity, JsonNode item) {
        entity.setCreatedAt(Times.parse(item.path("createdAt").asString(null)));
        entity.setCreatedBy(item.path("createdBy").asString(null));
        entity.setUpdatedAt(Times.parse(item.path("updatedAt").asString(null)));
        entity.setUpdatedBy(item.path("updatedBy").asString(null));
        entity.setDeletedAt(Times.parse(item.path("deletedAt").asString(null)));
    }
}
