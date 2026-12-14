package vn.timpte.backend.leads.service.impl;

import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.leads.dto.LeadResponse;
import vn.timpte.backend.leads.entity.Lead;

/** Entity → response mapping of the lead module. */
final class LeadViews {

    private LeadViews() {
    }

    static LeadResponse of(Lead l) {
        return new LeadResponse(l.getId(), l.getFullName(), l.getPhoneNumber(), l.getProgramName(), l.getProgramId(), l.getGoal(),
                l.getTargetTimeframe(), l.getSource(), l.getStatus(), Times.iso(l.getStatusChangedAt()), Times.iso(l.getCreatedAt()),
                l.getCreatedBy(), Times.iso(l.getUpdatedAt()), l.getUpdatedBy(), Times.iso(l.getDeletedAt()));
    }
}
