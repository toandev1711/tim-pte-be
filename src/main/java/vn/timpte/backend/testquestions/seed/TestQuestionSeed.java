package vn.timpte.backend.testquestions.seed;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.seed.SeedContributor;
import vn.timpte.backend.testquestions.entity.TestQuestion;
import vn.timpte.backend.testquestions.repository.TestQuestionRepository;

/** The question bank of the seed data (placement-exam.json → testQuestions). */
@Component
public class TestQuestionSeed implements SeedContributor {

    private final TestQuestionRepository repository;
    private final Clock clock;

    public TestQuestionSeed(TestQuestionRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public Set<String> collections() {
        return Set.of("testQuestions");
    }

    @Override
    public void seed(String collection, JsonNode value) {
        long seq = repository.maxInsertSeq();
        for (JsonNode item : value) {
            TestQuestion question = new TestQuestion();
            question.setId(item.path("id").asString());
            question.setInsertSeq(++seq);
            question.setCode(item.path("code").asString(null));
            question.setSection(item.path("section").asString(null));
            question.setTestTypes(item.hasNonNull("testTypes") ? item.get("testTypes") : null);
            question.setContent(item.path("content").asString(null));
            question.setOptions(item.hasNonNull("options") ? item.get("options") : null);
            question.setCorrectOptionIndex(item.path("correctOptionIndex").isNumber() ? item.get("correctOptionIndex").asInt() : null);
            question.setAudioUrl(item.path("audioUrl").asString(null));
            question.setSortOrder(item.path("sortOrder").isNumber() ? item.get("sortOrder").asLong() : null);
            question.setIsActive(item.path("isActive").isBoolean() ? item.get("isActive").asBoolean() : null);
            Instant created = Times.parse(item.path("createdAt").asString(null));
            question.setCreatedAt(created == null ? clock.instant() : created);
            question.setCreatedBy(item.path("createdBy").asString(null));
            Instant updated = Times.parse(item.path("updatedAt").asString(null));
            question.setUpdatedAt(updated == null ? question.getCreatedAt() : updated);
            question.setUpdatedBy(item.path("updatedBy").asString(null));
            question.setDeletedAt(Times.parse(item.path("deletedAt").asString(null)));
            repository.save(question);
        }
    }
}
