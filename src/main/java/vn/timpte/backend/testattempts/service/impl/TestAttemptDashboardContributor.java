package vn.timpte.backend.testattempts.service.impl;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.timpte.backend.admin.service.DashboardContributor;
import vn.timpte.backend.testattempts.entity.TestAttempt;
import vn.timpte.backend.testattempts.repository.TestAttemptRepository;

/**
 * FN-02: the placement-test numbers of the overview and the navigation badge. Pending = submitted
 * and the report not sent yet; overdue = pending past its 24 h due time (BR-31).
 */
@Component
public class TestAttemptDashboardContributor implements DashboardContributor {

    private final TestAttemptRepository attempts;
    private final AttemptViews views;

    public TestAttemptDashboardContributor(TestAttemptRepository attempts, AttemptViews views) {
        this.attempts = attempts;
        this.views = views;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> dashboard(Instant weekStart, Instant previousWeekStart) {
        List<TestAttempt> pending = pending();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("pendingTestCount", pending.size());
        out.put("overdueTestCount", pending.stream().filter(attempt -> views.dueOf(attempt).isOverdue()).count());
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> badges(Instant weekStart, Instant previousWeekStart) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("pendingTestCount", pending().size());
        return out;
    }

    private List<TestAttempt> pending() {
        return attempts.findByDeletedAtIsNullOrderByInsertSeqAsc().stream()
                .filter(attempt -> "SUBMITTED".equals(attempt.getStatus()) && !"REPORT_SENT".equals(attempt.getGradingStatus()))
                .toList();
    }
}
