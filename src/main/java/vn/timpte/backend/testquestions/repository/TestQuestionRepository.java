package vn.timpte.backend.testquestions.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.timpte.backend.testquestions.entity.TestQuestion;

public interface TestQuestionRepository extends JpaRepository<TestQuestion, String> {

    /** Every question, deleted ones too, in insertion order. */
    List<TestQuestion> findAllByOrderByInsertSeqAsc();

    /** Live (not deleted) questions in insertion order. */
    List<TestQuestion> findByDeletedAtIsNullOrderByInsertSeqAsc();

    Optional<TestQuestion> findByIdAndDeletedAtIsNull(String id);

    @Query("select coalesce(max(q.insertSeq), 0) from TestQuestion q")
    long maxInsertSeq();
}
