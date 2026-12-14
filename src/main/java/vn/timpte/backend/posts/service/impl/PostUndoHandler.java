package vn.timpte.backend.posts.service.impl;

import static vn.timpte.backend.posts.service.impl.PostRecords.ENTITY;
import static vn.timpte.backend.posts.service.impl.PostRecords.snapshot;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.posts.entity.Post;
import vn.timpte.backend.posts.repository.PostRepository;
import vn.timpte.backend.undo.service.UndoHandler;

/** BR-93: puts back the status / dates (bulk status) or {@code deletedAt} (bulk delete) of a post. */
@Component
public class PostUndoHandler implements UndoHandler {

    private final PostRepository repository;
    private final AuditService audit;
    private final Clock clock;

    public PostUndoHandler(PostRepository repository, AuditService audit, Clock clock) {
        this.repository = repository;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    public String entityType() {
        return ENTITY;
    }

    @Override
    @Transactional
    public boolean restore(String id, Map<String, Object> values, String actorId) {
        Post post = repository.findById(id).orElse(null);
        if (post == null) return false;
        Map<String, Object> before = snapshot(post);
        values.forEach((field, value) -> {
            switch (field) {
                case "status" -> post.setStatus((String) value);
                case "publishedAt" -> post.setPublishedAt((Instant) value);
                case "scheduledAt" -> post.setScheduledAt((Instant) value);
                case "deletedAt" -> post.setDeletedAt((Instant) value);
                default -> throw new IllegalArgumentException("Unknown post field " + field);
            }
        });
        Instant now = PostRecords.now(clock);
        EntityAudit.touched(post, actorId, now);
        audit.record(actorId, "UNDO", ENTITY, id, before, snapshot(post));
        return true;
    }
}
