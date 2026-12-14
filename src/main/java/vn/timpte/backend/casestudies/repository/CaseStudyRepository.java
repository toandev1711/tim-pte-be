package vn.timpte.backend.casestudies.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.timpte.backend.casestudies.entity.CaseStudy;

public interface CaseStudyRepository extends JpaRepository<CaseStudy, String> {

    /** Live stories in the order they were added. */
    List<CaseStudy> findByDeletedAtIsNullOrderBySeqAsc();

    Optional<CaseStudy> findByIdAndDeletedAtIsNull(String id);

    long countByCourseIdAndDeletedAtIsNull(String courseId);

    @Query("select c.slug from CaseStudy c where c.deletedAt is null")
    List<String> findLiveSlugs();

    @Query("select coalesce(max(c.seq), 0) from CaseStudy c")
    long maxSeq();
}
