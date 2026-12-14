package vn.timpte.backend.testattempts.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.timpte.backend.testattempts.entity.TestEvaluation;

public interface TestEvaluationRepository extends JpaRepository<TestEvaluation, String> {

    /** The live evaluation of an attempt (the first one, in insertion order). */
    Optional<TestEvaluation> findFirstByAttemptIdAndDeletedAtIsNullOrderByInsertSeqAsc(String attemptId);

    List<TestEvaluation> findByDeletedAtIsNullOrderByInsertSeqAsc();

    @Query("select coalesce(max(e.insertSeq), 0) from TestEvaluation e")
    long maxInsertSeq();
}
