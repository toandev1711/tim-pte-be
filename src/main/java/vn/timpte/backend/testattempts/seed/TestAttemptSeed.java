package vn.timpte.backend.testattempts.seed;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.persistence.BaseEntity;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.seed.SeedContributor;
import vn.timpte.backend.testattempts.entity.TestAnswer;
import vn.timpte.backend.testattempts.entity.TestAttempt;
import vn.timpte.backend.testattempts.entity.TestEvaluation;
import vn.timpte.backend.testattempts.repository.TestAnswerRepository;
import vn.timpte.backend.testattempts.repository.TestAttemptRepository;
import vn.timpte.backend.testattempts.repository.TestEvaluationRepository;

/** The demo attempts, their answers and evaluations (placement-exam.json), ids and audit fields kept. */
@Component
public class TestAttemptSeed implements SeedContributor {

    private final TestAttemptRepository attempts;
    private final TestAnswerRepository answers;
    private final TestEvaluationRepository evaluations;
    private final Clock clock;

    public TestAttemptSeed(TestAttemptRepository attempts, TestAnswerRepository answers, TestEvaluationRepository evaluations, Clock clock) {
        this.attempts = attempts;
        this.answers = answers;
        this.evaluations = evaluations;
        this.clock = clock;
    }

    @Override
    public Set<String> collections() {
        return Set.of("testAttempts", "testAnswers", "testEvaluations");
    }

    @Override
    public void seed(String collection, JsonNode value) {
        switch (collection) {
            case "testAttempts" -> seedAttempts(value);
            case "testAnswers" -> seedAnswers(value);
            case "testEvaluations" -> seedEvaluations(value);
            default -> {
            }
        }
    }

    private void seedAttempts(JsonNode value) {
        long seq = attempts.maxInsertSeq();
        for (JsonNode item : value) {
            TestAttempt attempt = new TestAttempt();
            attempt.setInsertSeq(++seq);
            attempt.setAttemptCode(string(item, "attemptCode"));
            attempt.setFullName(string(item, "fullName"));
            attempt.setPhoneNumber(string(item, "phoneNumber"));
            attempt.setHasConsent(bool(item, "hasConsent"));
            attempt.setConsentedAt(time(item, "consentedAt"));
            attempt.setStatus(string(item, "status"));
            attempt.setTestType(string(item, "testType"));
            attempt.setTargetGroup(string(item, "targetGroup"));
            attempt.setDeviceCheckedAt(time(item, "deviceCheckedAt"));
            attempt.setSubmittedAt(time(item, "submittedAt"));
            attempt.setGradingStatus(string(item, "gradingStatus"));
            attempt.setLearningNeeds(json(item, "learningNeeds"));
            attempt.setResultChannel(string(item, "resultChannel"));
            attempt.setResultEmail(string(item, "resultEmail"));
            attempt.setAccessTokenHash(string(item, "accessTokenHash"));
            attempt.setReportToken(string(item, "reportToken"));
            attempt.setReportPdfUrl(string(item, "reportPdfUrl"));
            attempt.setReportGeneratedAt(time(item, "reportGeneratedAt"));
            attempt.setReportSentAt(time(item, "reportSentAt"));
            attempt.setReportSentBy(string(item, "reportSentBy"));
            audit(attempt, item);
            attempts.save(attempt);
        }
    }

    private void seedAnswers(JsonNode value) {
        long seq = answers.maxInsertSeq();
        for (JsonNode item : value) {
            TestAnswer answer = new TestAnswer();
            answer.setInsertSeq(++seq);
            answer.setAttemptId(string(item, "attemptId"));
            answer.setQuestionId(string(item, "questionId"));
            answer.setSection(string(item, "section"));
            answer.setTextAnswer(string(item, "textAnswer"));
            answer.setSelectedOptionIndex(item.path("selectedOptionIndex").isNumber() ? item.get("selectedOptionIndex").asInt() : null);
            answer.setListenCount(item.path("listenCount").isNumber() ? item.get("listenCount").asInt() : null);
            answer.setDurationMs(item.path("durationMs").isNumber() ? item.get("durationMs").asLong() : null);
            answer.setAudioUrl(string(item, "audioUrl"));
            answer.setAudioPath(string(item, "audioPath"));
            answer.setRecordingAttempt(item.path("recordingAttempt").isNumber() ? item.get("recordingAttempt").asInt() : null);
            answer.setHasMicError(bool(item, "hasMicError"));
            audit(answer, item);
            answers.save(answer);
        }
    }

    private void seedEvaluations(JsonNode value) {
        long seq = evaluations.maxInsertSeq();
        for (JsonNode item : value) {
            TestEvaluation evaluation = new TestEvaluation();
            evaluation.setInsertSeq(++seq);
            evaluation.setAttemptId(string(item, "attemptId"));
            evaluation.setSkillLevels(json(item, "skillLevels"));
            evaluation.setSkillComments(json(item, "skillComments"));
            evaluation.setOverallLevel(item.path("overallLevel").isNumber() ? item.get("overallLevel").asInt() : null);
            evaluation.setLevelSummary(string(item, "levelSummary"));
            evaluation.setLearningOrientation(string(item, "learningOrientation"));
            evaluation.setRecommendedCourses(json(item, "recommendedCourses"));
            evaluation.setRoadmap(json(item, "roadmap"));
            evaluation.setInternalNote(string(item, "internalNote"));
            evaluation.setIsRoadmapAgreed(bool(item, "isRoadmapAgreed"));
            evaluation.setQuotedTuitionFee(item.path("quotedTuitionFee").isNumber() ? item.get("quotedTuitionFee").asLong() : null);
            evaluation.setResultStatus(string(item, "resultStatus"));
            evaluation.setGradedBy(string(item, "gradedBy"));
            evaluation.setGradedAt(time(item, "gradedAt"));
            audit(evaluation, item);
            evaluations.save(evaluation);
        }
    }

    private void audit(BaseEntity entity, JsonNode item) {
        entity.setId(item.path("id").asString());
        Instant created = time(item, "createdAt");
        entity.setCreatedAt(created == null ? clock.instant() : created);
        entity.setCreatedBy(string(item, "createdBy"));
        Instant updated = time(item, "updatedAt");
        entity.setUpdatedAt(updated == null ? entity.getCreatedAt() : updated);
        entity.setUpdatedBy(string(item, "updatedBy"));
        entity.setDeletedAt(time(item, "deletedAt"));
    }

    private static String string(JsonNode item, String field) {
        JsonNode value = item.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }

    private static Boolean bool(JsonNode item, String field) {
        JsonNode value = item.get(field);
        return value == null || value.isNull() ? null : value.asBoolean();
    }

    private static Instant time(JsonNode item, String field) {
        return Times.parse(string(item, field));
    }

    private static JsonNode json(JsonNode item, String field) {
        JsonNode value = item.get(field);
        return value == null || value.isNull() ? null : value;
    }
}
