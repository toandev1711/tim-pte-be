package vn.timpte.backend.testattempts.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.timpte.backend.testattempts.entity.TestAnswer;

public interface TestAnswerRepository extends JpaRepository<TestAnswer, String> {

    /** Live answers of an attempt in insertion order. */
    List<TestAnswer> findByAttemptIdAndDeletedAtIsNullOrderByInsertSeqAsc(String attemptId);

    /** The live answer of an attempt to a question (the first one, in insertion order). */
    Optional<TestAnswer> findFirstByAttemptIdAndQuestionIdAndDeletedAtIsNullOrderByInsertSeqAsc(String attemptId, String questionId);

    boolean existsByAttemptIdAndDeletedAtIsNull(String attemptId);

    /** questionId → number of answers, every record included (like the original count). */
    @Query("select a.questionId, count(a) from TestAnswer a group by a.questionId")
    List<Object[]> countByQuestion();

    @Query("select coalesce(max(a.insertSeq), 0) from TestAnswer a")
    long maxInsertSeq();
}
