package vn.timpte.backend.courses.service.impl;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.courses.dto.CourseResponse;
import vn.timpte.backend.courses.entity.Course;
import vn.timpte.backend.courses.repository.CourseRepository;
import vn.timpte.backend.undo.service.UndoHandler;

/** BR-93: puts back {@code isHidden} after a bulk visibility change. */
@Component
public class CourseUndoHandler implements UndoHandler {

    private final CourseRepository repository;
    private final AuditService audit;
    private final Clock clock;

    public CourseUndoHandler(CourseRepository repository, AuditService audit, Clock clock) {
        this.repository = repository;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    public String entityType() {
        return CourseServiceImpl.NAME;
    }

    @Override
    @Transactional
    public boolean restore(String id, Map<String, Object> values, String actorId) {
        Course course = repository.findById(id).orElse(null);
        if (course == null) return false;
        CourseResponse before = CourseViews.admin(course, null);
        if (values.get("isHidden") instanceof Boolean hidden) course.setIsHidden(hidden);
        EntityAudit.touched(course, actorId, clock.instant().truncatedTo(ChronoUnit.MILLIS));
        repository.save(course);
        audit.record(actorId, "UNDO", CourseServiceImpl.NAME, id, before, CourseViews.admin(course, null));
        return true;
    }
}
