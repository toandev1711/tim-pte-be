package vn.timpte.backend.testquestions.service.impl;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.timpte.backend.testquestions.dto.QuestionRef;
import vn.timpte.backend.testquestions.entity.TestQuestion;
import vn.timpte.backend.testquestions.repository.TestQuestionRepository;
import vn.timpte.backend.testquestions.service.TestQuestionLookupService;

@Service
public class TestQuestionLookupServiceImpl implements TestQuestionLookupService {

    private final TestQuestionRepository repository;

    public TestQuestionLookupServiceImpl(TestQuestionRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, QuestionRef> allById() {
        Map<String, QuestionRef> out = new LinkedHashMap<>();
        // The first record with an id wins, like Array.prototype.find.
        for (TestQuestion item : repository.findAllByOrderByInsertSeqAsc()) out.putIfAbsent(item.getId(), toRef(item));
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<QuestionRef> findLive(String id) {
        return repository.findByIdAndDeletedAtIsNull(id).map(TestQuestionLookupServiceImpl::toRef);
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionRef> live() {
        return repository.findByDeletedAtIsNullOrderByInsertSeqAsc().stream().map(TestQuestionLookupServiceImpl::toRef).toList();
    }

    private static QuestionRef toRef(TestQuestion item) {
        return new QuestionRef(item.getId(), item.getCode(), item.getSection(), item.testTypeList(), item.getContent(), item.getOptions(),
                item.getCorrectOptionIndex(), item.getAudioUrl(), item.getSortOrder(), Boolean.TRUE.equals(item.getIsActive()), item.isDeleted());
    }
}
