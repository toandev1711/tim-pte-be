package vn.timpte.backend.courses.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.timpte.backend.courses.entity.Course;

public interface CourseRepository extends JpaRepository<Course, String> {

    /** Live courses in the order they were added. */
    List<Course> findByDeletedAtIsNullOrderBySeqAsc();

    Optional<Course> findByIdAndDeletedAtIsNull(String id);

    boolean existsByIdAndDeletedAtIsNull(String id);

    @Query("select c.slug from Course c where c.deletedAt is null")
    List<String> findLiveSlugs();

    @Query("select coalesce(max(c.seq), 0) from Course c")
    long maxSeq();
}
