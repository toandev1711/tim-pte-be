package vn.timpte.backend.courses.service;

import java.util.List;
import java.util.Optional;
import vn.timpte.backend.courses.dto.CourseSummary;

/**
 * Read-only access to live (not deleted) courses for other modules (case studies, leads) and
 * the admin lookups. Kept apart from {@link CourseService} so those modules do not depend on
 * the course admin (which itself reads case studies).
 */
public interface CourseLookupService {

    Optional<CourseSummary> findLive(String id);

    boolean existsLive(String id);

    /** Every live course, in the order they were added. */
    List<CourseSummary> findAllLive();
}
