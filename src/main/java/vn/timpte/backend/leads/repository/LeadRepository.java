package vn.timpte.backend.leads.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.timpte.backend.leads.entity.Lead;

public interface LeadRepository extends JpaRepository<Lead, String> {

    /** Live leads in the order they were added. */
    List<Lead> findByDeletedAtIsNullOrderBySeqAsc();

    Optional<Lead> findByIdAndDeletedAtIsNull(String id);

    @Query("select coalesce(max(l.seq), 0) from Lead l")
    long maxSeq();
}
