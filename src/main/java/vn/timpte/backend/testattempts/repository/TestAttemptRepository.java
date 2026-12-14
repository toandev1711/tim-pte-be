package vn.timpte.backend.testattempts.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.timpte.backend.testattempts.entity.TestAttempt;

public interface TestAttemptRepository extends JpaRepository<TestAttempt, String> {

    /** Live attempts in insertion order (the list's natural order). */
    List<TestAttempt> findByDeletedAtIsNullOrderByInsertSeqAsc();

    Optional<TestAttempt> findByIdAndDeletedAtIsNull(String id);

    /** The live attempt of a report link (the first one, in insertion order). */
    Optional<TestAttempt> findFirstByReportTokenAndDeletedAtIsNullOrderByInsertSeqAsc(String reportToken);

    /** Codes of every attempt, deleted ones included (new codes must not repeat any of them). */
    @Query("select a.attemptCode from TestAttempt a")
    List<String> findAllAttemptCodes();

    @Query("select coalesce(max(a.insertSeq), 0) from TestAttempt a")
    long maxInsertSeq();
}
