package vn.timpte.backend.posts.service.impl;

import static vn.timpte.backend.posts.service.impl.PostRecords.ENTITY;
import static vn.timpte.backend.posts.service.impl.PostRecords.PUBLISHED;
import static vn.timpte.backend.posts.service.impl.PostRecords.SCHEDULED;
import static vn.timpte.backend.posts.service.impl.PostRecords.SYSTEM;
import static vn.timpte.backend.posts.service.impl.PostRecords.snapshot;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.posts.entity.Post;
import vn.timpte.backend.posts.repository.PostRepository;
import vn.timpte.backend.posts.service.ScheduledPostPublisher;

@Service
public class ScheduledPostPublisherImpl implements ScheduledPostPublisher {

    private static final long MIN_INTERVAL_MILLIS = 60_000;

    private final PostRepository repository;
    private final AuditService audit;
    private final Clock clock;
    /** Its own transaction: the publisher also runs before read-only requests. */
    private final TransactionTemplate transaction;
    private long lastRun;

    public ScheduledPostPublisherImpl(PostRepository repository, AuditService audit, Clock clock, PlatformTransactionManager transactionManager) {
        this.repository = repository;
        this.audit = audit;
        this.clock = clock;
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** J-01, every minute. */
    @Scheduled(fixedRate = MIN_INTERVAL_MILLIS, initialDelay = MIN_INTERVAL_MILLIS)
    public void run() {
        publishDue(true);
    }

    /**
     * J-01: every live SCHEDULED post whose {@code scheduledAt} has passed becomes PUBLISHED with
     * {@code publishedAt = scheduledAt} (audit PUBLISH_SCHEDULED by SYSTEM). Unless forced, at most
     * once a minute.
     */
    @Override
    public void publishDue(boolean force) {
        Instant now = PostRecords.now(clock);
        synchronized (this) {
            if (!force && now.toEpochMilli() - lastRun < MIN_INTERVAL_MILLIS) return;
            lastRun = now.toEpochMilli();
        }
        transaction.executeWithoutResult(status -> {
            for (Post post : repository.findByStatusAndScheduledAtLessThanEqualAndDeletedAtIsNullOrderByListSeqAsc(SCHEDULED, now)) {
                Map<String, Object> before = snapshot(post);
                post.setStatus(PUBLISHED);
                post.setPublishedAt(post.getScheduledAt());
                post.setScheduledAt(null);
                EntityAudit.touched(post, SYSTEM, now);
                audit.record(SYSTEM, "PUBLISH_SCHEDULED", ENTITY, post.getId(), before, snapshot(post));
            }
        });
    }
}
