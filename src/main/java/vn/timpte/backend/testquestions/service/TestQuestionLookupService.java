package vn.timpte.backend.testquestions.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import vn.timpte.backend.testquestions.dto.QuestionRef;

/** Read access to the question bank for the placement-test attempts module. */
public interface TestQuestionLookupService {

    /** Every question by id, also switched-off or deleted ones: old answers still point at them. */
    Map<String, QuestionRef> allById();

    /** A live (not deleted) question. */
    Optional<QuestionRef> findLive(String id);

    /** Live questions in the bank's own order. */
    List<QuestionRef> live();
}
