package vn.timpte.backend.testattempts.service.impl;

import java.util.Map;
import org.springframework.stereotype.Component;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.testattempts.entity.TestAttempt;
import vn.timpte.backend.testattempts.repository.TestAttemptRepository;
import vn.timpte.backend.undo.service.UndoHandler;

/** BR-93: puts back what a bulk delete of attempts changed (their {@code deletedAt}). */
@Component
public class TestAttemptUndoHandler implements UndoHandler {

    private final TestAttemptRepository attempts;
    private final AttemptViews views;
    private final AuditService audit;

    public TestAttemptUndoHandler(TestAttemptRepository attempts, AttemptViews views, AuditService audit) {
        this.attempts = attempts;
        this.views = views;
        this.audit = audit;
    }

    @Override
    public String entityType() {
        return AttemptViews.NAME;
    }

    @Override
    public boolean restore(String id, Map<String, Object> values, String actorId) {
        TestAttempt attempt = attempts.findById(id).orElse(null);
        if (attempt == null) return false;
        Map<String, Object> before = attempt.snapshot();
        if (values.containsKey("deletedAt")) {
            Object deletedAt = values.get("deletedAt");
            attempt.setDeletedAt(deletedAt == null ? null : Times.parse(String.valueOf(deletedAt)));
        }
        EntityAudit.touched(attempt, actorId, views.now());
        attempts.save(attempt);
        audit.record(actorId, "UNDO", AttemptViews.NAME, id, before, attempt.snapshot());
        return true;
    }
}
