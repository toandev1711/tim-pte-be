package vn.timpte.backend.testattempts.service.impl;

import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.timpte.backend.testattempts.repository.TestAnswerRepository;
import vn.timpte.backend.testattempts.service.TestAnswerCountService;

@Service
public class TestAnswerCountServiceImpl implements TestAnswerCountService {

    private final TestAnswerRepository answers;

    public TestAnswerCountServiceImpl(TestAnswerRepository answers) {
        this.answers = answers;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Long> answerCounts() {
        Map<String, Long> counts = new HashMap<>();
        for (Object[] row : answers.countByQuestion()) counts.put((String) row[0], ((Number) row[1]).longValue());
        return counts;
    }
}
