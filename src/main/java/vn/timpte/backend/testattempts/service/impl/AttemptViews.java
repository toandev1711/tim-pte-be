package vn.timpte.backend.testattempts.service.impl;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.NullNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.node.StringNode;
import vn.timpte.backend.common.enums.PlacementRules;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.util.JsCoercion;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.testattempts.dto.AnswerView;
import vn.timpte.backend.testattempts.dto.AttemptListRow;
import vn.timpte.backend.testattempts.dto.AutoScore;
import vn.timpte.backend.testattempts.dto.DictationAnswerView;
import vn.timpte.backend.testattempts.dto.EvaluationView;
import vn.timpte.backend.testattempts.dto.ReadingAnswerView;
import vn.timpte.backend.testattempts.dto.RequestOrigin;
import vn.timpte.backend.testattempts.dto.SpeakingAnswerView;
import vn.timpte.backend.testattempts.dto.WritingAnswerView;
import vn.timpte.backend.testattempts.entity.TestAnswer;
import vn.timpte.backend.testattempts.entity.TestAttempt;
import vn.timpte.backend.testattempts.entity.TestEvaluation;
import vn.timpte.backend.testattempts.repository.TestAnswerRepository;
import vn.timpte.backend.testattempts.repository.TestEvaluationRepository;
import vn.timpte.backend.testattempts.service.TestRecommendationService;
import vn.timpte.backend.testquestions.dto.QuestionRef;
import vn.timpte.backend.testquestions.service.TestQuestionLookupService;

/**
 * What the admin and the public report share: the answers of an attempt with their questions,
 * the automatic marking (BR-23, BR-24), due times (BR-31), the grading status (BR-22), the
 * draft evaluation (BR-25) and the views built from them. Called inside the services'
 * transactions.
 */
@Component
public class AttemptViews {

    static final String NAME = "testAttempts";
    static final List<String> SECTION_ORDER = List.of("READ_ALOUD", "REPEAT_SENTENCE", "WRITE_FROM_DICTATION", "READING", "WRITING");
    static final Map<String, String> SECTION_SKILL = Map.of("READ_ALOUD", "SPEAKING", "REPEAT_SENTENCE", "SPEAKING",
            "WRITE_FROM_DICTATION", "LISTENING", "READING", "READING", "WRITING", "WRITING");
    static final List<String> SKILL_KEYS = List.of("speaking", "listening", "reading", "writing");
    private static final Pattern NOT_WORD = Pattern.compile("[^a-z0-9'" + JsCoercion.JS_SPACE + "]");
    private static final Pattern SPACES = Pattern.compile("[" + JsCoercion.JS_SPACE + "]+");

    /** An answer and its question (null when the question no longer exists). */
    public record AnswerRow(TestAnswer answer, QuestionRef question) {
    }

    /** BR-31 */
    public record Due(String resultDueAt, Long hoursRemaining, boolean isOverdue) {
    }

    private final TestAnswerRepository answers;
    private final TestEvaluationRepository evaluations;
    private final TestQuestionLookupService questions;
    private final TestRecommendationService recommendations;
    private final JsonMapper mapper;
    private final Clock clock;
    private final String webBaseUrl;

    public AttemptViews(TestAnswerRepository answers, TestEvaluationRepository evaluations, TestQuestionLookupService questions,
                        TestRecommendationService recommendations, JsonMapper mapper, Clock clock,
                        @Value("${app.web-base-url:}") String webBaseUrl) {
        this.answers = answers;
        this.evaluations = evaluations;
        this.questions = questions;
        this.recommendations = recommendations;
        this.mapper = mapper;
        this.clock = clock;
        this.webBaseUrl = webBaseUrl == null ? "" : webBaseUrl.trim();
    }

    Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }

    JsonMapper mapper() {
        return mapper;
    }

    // ------------------------------------------------------------------ lookups

    /** The answers of an attempt with their questions, in section then question order. */
    List<AnswerRow> answersOf(String attemptId) {
        Map<String, QuestionRef> byId = questions.allById();
        List<AnswerRow> rows = new ArrayList<>();
        for (TestAnswer answer : answers.findByAttemptIdAndDeletedAtIsNullOrderByInsertSeqAsc(attemptId)) {
            rows.add(new AnswerRow(answer, byId.get(answer.getQuestionId())));
        }
        rows.sort(Comparator.<AnswerRow>comparingInt(row -> SECTION_ORDER.indexOf(row.answer().getSection()))
                .thenComparingLong(row -> row.question() == null || row.question().sortOrder() == null ? 0 : row.question().sortOrder()));
        return rows;
    }

    TestEvaluation evaluationOf(String attemptId) {
        return evaluations.findFirstByAttemptIdAndDeletedAtIsNullOrderByInsertSeqAsc(attemptId).orElse(null);
    }

    /** The live evaluations by attempt (the first of each attempt). */
    Map<String, TestEvaluation> evaluationsByAttempt() {
        Map<String, TestEvaluation> out = new HashMap<>();
        for (TestEvaluation evaluation : evaluations.findByDeletedAtIsNullOrderByInsertSeqAsc()) out.putIfAbsent(evaluation.getAttemptId(), evaluation);
        return out;
    }

    /** Skills graded in a test, lower case ("speaking"…), in report order. */
    static List<String> skillsOf(String testType) {
        List<String> skills = testType == null ? null : PlacementRules.SKILLS.get(testType);
        return skills == null ? List.of() : skills.stream().map(skill -> skill.toLowerCase(Locale.ROOT)).toList();
    }

    /** BR-22: abandoned unless submitted; a submitted attempt is NOT_GRADED until graded. */
    static String gradingStatusOf(TestAttempt attempt) {
        if (!"SUBMITTED".equals(attempt.getStatus())) return "ABANDONED";
        return attempt.getGradingStatus() == null ? "NOT_GRADED" : attempt.getGradingStatus();
    }

    /** BR-31: due 24 h after submission; overdue until the report is sent. */
    Due dueOf(TestAttempt attempt) {
        if (!"SUBMITTED".equals(attempt.getStatus()) || attempt.getSubmittedAt() == null) return new Due(null, null, false);
        Instant due = attempt.getSubmittedAt().plus(Duration.ofHours(PlacementRules.RESULT_DUE_HOURS));
        long left = due.toEpochMilli() - clock.millis();
        return new Due(Times.iso(due), left / 3_600_000, left < 0 && !"REPORT_SENT".equals(attempt.getGradingStatus()));
    }

    /** {@code attempt.learningNeeds?.targetScore ?? null}. */
    static JsonNode needsValue(TestAttempt attempt, String key) {
        JsonNode value = JsCoercion.prop(attempt.getLearningNeeds(), key);
        return JsCoercion.isNullish(value) ? null : value;
    }

    /** One row of the admin list; {@code evaluation} is the attempt's evaluation or null. */
    AttemptListRow listRow(TestAttempt attempt, TestEvaluation evaluation) {
        Due due = dueOf(attempt);
        return new AttemptListRow(attempt.getId(), attempt.getAttemptCode(), Times.iso(attempt.getCreatedAt()), attempt.getFullName(),
                attempt.getPhoneNumber(), attempt.getStatus(), attempt.getTestType(), attempt.getTargetGroup(), needsValue(attempt, "targetScore"),
                Times.iso(attempt.getSubmittedAt()), gradingStatusOf(attempt), evaluation == null ? null : evaluation.getResultStatus(),
                Times.iso(attempt.getReportGeneratedAt()), due.resultDueAt(), due.hoursRemaining(), due.isOverdue());
    }

    // ------------------------------------------------------------------ automatic marking

    static List<String> words(String value) {
        String lower = (value == null ? "" : value).toLowerCase(Locale.ROOT);
        String cleaned = NOT_WORD.matcher(lower).replaceAll(" ");
        List<String> out = new ArrayList<>();
        for (String word : SPACES.split(cleaned)) if (!word.isEmpty()) out.add(word);
        return out;
    }

    /** BR-23: each word of the key counts once if the answer still has it, in any order. Returns {correct, total}. */
    static int[] wfdMatch(String answer, String key) {
        Map<String, Integer> pool = new HashMap<>();
        for (String word : words(answer)) pool.merge(word, 1, Integer::sum);
        int correct = 0;
        List<String> expected = words(key);
        for (String word : expected) {
            Integer left = pool.get(word);
            if (left != null && left > 0) {
                correct++;
                pool.put(word, left - 1);
            }
        }
        return new int[] {correct, expected.size()};
    }

    /** BR-23, BR-24 */
    static AutoScore autoScoreOf(TestAttempt attempt, List<AnswerRow> rows) {
        int correctWords = 0;
        int totalWords = 0;
        int correctReading = 0;
        for (AnswerRow row : rows) {
            TestAnswer answer = row.answer();
            QuestionRef question = row.question();
            if ("WRITE_FROM_DICTATION".equals(answer.getSection())) {
                int[] match = wfdMatch(answer.getTextAnswer(), question == null ? null : question.content());
                correctWords += match[0];
                totalWords += match[1];
            }
            if ("READING".equals(answer.getSection()) && question != null && Objects.equals(answer.getSelectedOptionIndex(), question.correctOptionIndex())) {
                correctReading++;
            }
        }
        List<Integer> thresholds = attempt.getTestType() == null ? null : PlacementRules.WFD_LEVEL_THRESHOLDS.get(attempt.getTestType());
        if (thresholds == null) thresholds = PlacementRules.WFD_LEVEL_THRESHOLDS.get("PTE_24_42");
        int level = correctWords <= thresholds.get(0) ? 1 : correctWords <= thresholds.get(1) ? 2 : correctWords <= thresholds.get(2) ? 3 : 4;
        AutoScore.WfdScore writeFromDictation = new AutoScore.WfdScore(correctWords, totalWords, level);
        if (!"PTE_43_PLUS".equals(attempt.getTestType())) return new AutoScore(writeFromDictation, null);
        int totalCount = PlacementRules.READING_QUESTION_COUNT;
        double score = Math.round(((double) correctReading / totalCount) * 100) / 10.0;
        return new AutoScore(writeFromDictation, new AutoScore.ReadingScore(correctReading, totalCount, JsCoercion.jsNumber(score),
                score <= PlacementRules.READING_LEVEL_1_MAX ? 1 : 4));
    }

    /** One answer as the admin and the report's answer page show it. */
    static AnswerView answerView(AnswerRow row, Function<TestAnswer, String> audioUrlOf) {
        TestAnswer answer = row.answer();
        QuestionRef question = row.question();
        String section = answer.getSection();
        String questionCode = question != null && question.code() != null ? question.code() : answer.getQuestionId();
        String skill = section == null ? null : SECTION_SKILL.get(section);
        String content = question == null ? null : question.content();
        if ("READ_ALOUD".equals(section) || "REPEAT_SENTENCE".equals(section)) {
            boolean hasAudio = answer.getAudioPath() != null && !answer.getAudioPath().isEmpty();
            return new SpeakingAnswerView(answer.getQuestionId(), questionCode, section, skill,
                    "READ_ALOUD".equals(section) ? content : null, "REPEAT_SENTENCE".equals(section) ? content : null,
                    hasAudio ? audioUrlOf.apply(answer) : null, answer.getRecordingAttempt(), answer.getDurationMs(), Boolean.TRUE.equals(answer.getHasMicError()));
        }
        if ("WRITE_FROM_DICTATION".equals(section)) {
            int[] match = wfdMatch(answer.getTextAnswer(), content);
            return new DictationAnswerView(answer.getQuestionId(), questionCode, section, skill, null, content,
                    answer.getTextAnswer() == null ? "" : answer.getTextAnswer(), answer.getListenCount() == null ? 0 : answer.getListenCount(), match[0], match[1]);
        }
        if ("READING".equals(section)) {
            JsonNode options = question == null || question.options() == null ? JsonNodeFactory.instance.arrayNode() : question.options();
            Integer selected = answer.getSelectedOptionIndex();
            Integer correct = question == null ? null : question.correctOptionIndex();
            JsonNode key = correct == null || !options.isArray() ? null : options.get(correct);
            return new ReadingAnswerView(answer.getQuestionId(), questionCode, section, skill, content,
                    key == null || key.isNull() ? null : key, options, selected, selected != null && selected.equals(correct));
        }
        return new WritingAnswerView(answer.getQuestionId(), questionCode, section, skill, content, null,
                answer.getTextAnswer() == null ? "" : answer.getTextAnswer(), answer.getDurationMs());
    }

    // ------------------------------------------------------------------ evaluations

    /** What the grading form starts from before the first save (BR-24, BR-25). */
    EvaluationView draftEvaluation(TestAttempt attempt, AutoScore autoScore) {
        List<String> skills = skillsOf(attempt.getTestType());
        Map<String, Integer> levels = new LinkedHashMap<>();
        for (String key : SKILL_KEYS) levels.put(key, null);
        if (skills.contains("listening")) levels.put("listening", autoScore.writeFromDictation().suggestedLevel());
        if (skills.contains("reading") && autoScore.reading() != null) levels.put("reading", autoScore.reading().suggestedLevel());
        ObjectNode skillLevels = mapper.createObjectNode();
        ObjectNode skillComments = mapper.createObjectNode();
        for (String key : SKILL_KEYS) {
            Integer level = levels.get(key);
            if (level == null) skillLevels.putNull(key);
            else skillLevels.put(key, level);
            skillComments.set(key, level != null && level != 0
                    ? recommendations.feedbackTemplate(attempt.getTestType(), key.toUpperCase(Locale.ROOT), level)
                    : StringNode.valueOf(""));
        }
        return new EvaluationView(skillLevels, skillComments, null, "", "", mapper.createArrayNode(), null, "", false, null, null, null, null);
    }

    static EvaluationView evaluationView(TestEvaluation evaluation) {
        return new EvaluationView(evaluation.getSkillLevels(), evaluation.getSkillComments(), evaluation.getOverallLevel(), evaluation.getLevelSummary(),
                evaluation.getLearningOrientation(), evaluation.getRecommendedCourses(), evaluation.getRoadmap(), evaluation.getInternalNote(),
                evaluation.getIsRoadmapAgreed(), evaluation.getQuotedTuitionFee(), evaluation.getResultStatus(), evaluation.getGradedBy(),
                Times.iso(evaluation.getGradedAt()));
    }

    /** Copies a view's fields onto a stored evaluation (gradedAt as given). */
    static void applyView(TestEvaluation target, EvaluationView view, Instant gradedAt) {
        target.setSkillLevels(view.skillLevels());
        target.setSkillComments(view.skillComments());
        target.setOverallLevel(view.overallLevel());
        target.setLevelSummary(view.levelSummary());
        target.setLearningOrientation(view.learningOrientation());
        target.setRecommendedCourses(view.recommendedCourses());
        target.setRoadmap(view.roadmap() == null || view.roadmap().isNull() ? null : view.roadmap());
        target.setInternalNote(view.internalNote());
        target.setIsRoadmapAgreed(view.isRoadmapAgreed());
        target.setQuotedTuitionFee(view.quotedTuitionFee());
        target.setResultStatus(view.resultStatus());
        target.setGradedBy(view.gradedBy());
        target.setGradedAt(gradedAt);
    }

    static JsonNode orNull(JsonNode value) {
        return value == null ? NullNode.getInstance() : value;
    }

    static ArrayNode emptyArray() {
        return JsonNodeFactory.instance.arrayNode();
    }

    // ------------------------------------------------------------------ links

    static String reportPath(String token) {
        return "/kiem-tra-dau-vao/bao-cao?t=" + token;
    }

    static String answersPath(String token, String skill) {
        return "/kiem-tra-dau-vao/bai-lam/" + token + "/" + skill;
    }

    /** The site's address for report links: app.web-base-url, else where the request came from. */
    String webBaseOf(RequestOrigin origin) {
        if (!webBaseUrl.isEmpty()) return webBaseUrl.endsWith("/") ? webBaseUrl.substring(0, webBaseUrl.length() - 1) : webBaseUrl;
        if (origin == null) return "";
        String forwardedHost = origin.forwardedHost() == null ? "" : JsCoercion.trim(origin.forwardedHost().split(",", -1)[0]);
        if (!forwardedHost.isEmpty()) {
            String proto = origin.forwardedProto() == null ? "https" : JsCoercion.trim(origin.forwardedProto().split(",", -1)[0]);
            return proto + "://" + forwardedHost;
        }
        for (String header : new String[] {origin.origin(), origin.referer()}) {
            if (header == null || header.isEmpty()) continue;
            String found = originOf(header);
            if (found != null) return found;
        }
        return "";
    }

    /** {@code new URL(value).origin}, or null when it is not an absolute URL. */
    private static String originOf(String value) {
        try {
            URI uri = new URI(value.trim());
            String scheme = uri.getScheme();
            if (scheme == null) return null;
            scheme = scheme.toLowerCase(Locale.ROOT);
            int defaultPort = switch (scheme) {
                case "http", "ws" -> 80;
                case "https", "wss" -> 443;
                case "ftp" -> 21;
                default -> -2;
            };
            if (defaultPort == -2) return "null";
            if (uri.getHost() == null) return null;
            int port = uri.getPort();
            return scheme + "://" + uri.getHost().toLowerCase(Locale.ROOT) + (port == -1 || port == defaultPort ? "" : ":" + port);
        } catch (Exception e) {
            return null;
        }
    }

    static AppException attemptNotFound() {
        return new AppException(ErrorCode.TEST_ATTEMPT_NOT_FOUND);
    }
}
