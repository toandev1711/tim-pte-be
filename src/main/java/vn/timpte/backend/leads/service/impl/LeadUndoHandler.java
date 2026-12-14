package vn.timpte.backend.leads.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.leads.dto.LeadResponse;
import vn.timpte.backend.leads.entity.Lead;
import vn.timpte.backend.leads.repository.LeadRepository;
import vn.timpte.backend.undo.service.UndoHandler;

/**
 * BR-93: puts back what a bulk action changed on a lead: {@code status} + {@code statusChangedAt}
 * (bulk status, no history row) or {@code deletedAt} (bulk delete).
 */
@Component
public class LeadUndoHandler implements UndoHandler {

    private final LeadRepository repository;
    private final AuditService audit;
    private final Clock clock;

    public LeadUndoHandler(LeadRepository repository, AuditService audit, Clock clock) {
        this.repository = repository;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    public String entityType() {
        return LeadServiceImpl.NAME;
    }

    @Override
    @Transactional
    public boolean restore(String id, Map<String, Object> values, String actorId) {
        Lead lead = repository.findById(id).orElse(null);
        if (lead == null) return false;
        LeadResponse before = LeadViews.of(lead);
        if (values.containsKey("status")) lead.setStatus((String) values.get("status"));
        if (values.containsKey("statusChangedAt")) lead.setStatusChangedAt((Instant) values.get("statusChangedAt"));
        if (values.containsKey("deletedAt")) lead.setDeletedAt((Instant) values.get("deletedAt"));
        EntityAudit.touched(lead, actorId, clock.instant().truncatedTo(ChronoUnit.MILLIS));
        repository.save(lead);
        audit.record(actorId, "UNDO", LeadServiceImpl.NAME, id, before, LeadViews.of(lead));
        return true;
    }
}
