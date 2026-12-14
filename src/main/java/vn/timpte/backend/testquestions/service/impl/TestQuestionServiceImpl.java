package vn.timpte.backend.testquestions.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.node.StringNode;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.common.enums.Enums;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.exception.ErrorDetail;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.common.response.PageResult;
import vn.timpte.backend.common.util.JsCoercion;
import vn.timpte.backend.common.util.Slugs;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.common.web.ListQuery;
import vn.timpte.backend.testattempts.service.TestAnswerCountService;
import vn.timpte.backend.testquestions.dto.SectionCount;
import vn.timpte.backend.testquestions.dto.TestQuestionAdminResponse;
import vn.timpte.backend.testquestions.dto.TestQuestionPublicResponse;
import vn.timpte.backend.testquestions.entity.TestQuestion;
import vn.timpte.backend.testquestions.repository.TestQuestionRepository;
import vn.timpte.backend.testquestions.service.TestQuestionService;

@Service
public class TestQuestionServiceImpl implements TestQuestionService {

    private static final String NAME = "testQuestions";
    private static final List<String> SECTIONS = List.copyOf(Enums.TEST_SECTION.keySet());
    private static final Map<String, String> CODE_PREFIX = Map.of(
            "READ_ALOUD", "RA", "REPEAT_SENTENCE", "RS", "WRITE_FROM_DICTATION", "WFD", "READING", "RD", "WRITING", "WR");

    /** The fields a question form sets (the result of {@code build}). */
    private record Fields(String code, String section, ArrayNode testTypes, String content, ArrayNode options,
                          Integer correctOptionIndex, String audioUrl, Long sortOrder, boolean isActive) {
    }

    private final TestQuestionRepository repository;
    private final TestAnswerCountService answerCountService;
    private final AuditService audit;
    private final JsonMapper mapper;
    private final Clock clock;

    public TestQuestionServiceImpl(TestQuestionRepository repository, TestAnswerCountService answerCountService, AuditService audit,
                                   JsonMapper mapper, Clock clock) {
        this.repository = repository;
        this.answerCountService = answerCountService;
        this.audit = audit;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<TestQuestionAdminResponse> list(Map<String, String> params) {
        ListQuery query = ListQuery.from(params, "createdAt:desc");
        String testType = params.get("testType");
        String section = params.get("section");
        String active = params.get("isActive");
        String keyword = Slugs.searchable(query.keyword());
        List<TestQuestion> items = new ArrayList<>(repository.findByDeletedAtIsNullOrderByInsertSeqAsc());
        if (testType != null && !testType.isEmpty()) items.removeIf(item -> !item.testTypeList().contains(testType));
        if (section != null && !section.isEmpty()) items.removeIf(item -> !section.equals(item.getSection()));
        if ("true".equals(active) || "false".equals(active)) {
            Boolean wanted = Boolean.valueOf(active);
            items.removeIf(item -> !Objects.equals(item.getIsActive(), wanted));
        }
        if (!keyword.isEmpty()) items.removeIf(item -> !Slugs.searchable(item.getCode() + " " + item.getContent()).contains(keyword));
        Map<String, Long> counts = answerCountService.answerCounts();
        List<TestQuestionAdminResponse> rows = ordered(items).stream().map(item -> toAdmin(item, counts)).toList();
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("sectionCounts", sectionCounts());
        return PageResult.of(rows, query.page(), query.pageSize(), meta);
    }

    @Override
    @Transactional(readOnly = true)
    public TestQuestionAdminResponse get(String id) {
        return toAdmin(findOr404(id), answerCountService.answerCounts());
    }

    @Override
    @Transactional
    public TestQuestionAdminResponse create(ObjectNode body, String actorId) {
        Fields fields = build(body, null);
        TestQuestion item = new TestQuestion();
        apply(item, fields);
        item.setInsertSeq(repository.maxInsertSeq() + 1);
        EntityAudit.created(item, actorId, now());
        repository.save(item);
        audit.record(actorId, "CREATE", NAME, item.getId(), null, item.snapshot());
        return toAdmin(item, answerCountService.answerCounts());
    }

    @Override
    @Transactional
    public TestQuestionAdminResponse update(String id, ObjectNode body, String actorId) {
        TestQuestion item = findOr404(id);
        Map<String, Long> counts = answerCountService.answerCounts();
        Fields fields = build(body, item);
        if (counts.getOrDefault(item.getId(), 0L) > 0 && contentChanged(fields, item)) throw new AppException(ErrorCode.QUESTION_IN_USE);
        Map<String, Object> before = item.snapshot();
        apply(item, fields);
        EntityAudit.touched(item, actorId, now());
        repository.save(item);
        audit.record(actorId, "UPDATE", NAME, item.getId(), before, item.snapshot());
        return toAdmin(item, counts);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TestQuestionPublicResponse> publicList(String testType) {
        List<TestQuestion> items = repository.findByDeletedAtIsNullOrderByInsertSeqAsc().stream()
                .filter(item -> Boolean.TRUE.equals(item.getIsActive()) && (testType == null || testType.isEmpty() || item.testTypeList().contains(testType)))
                .toList();
        return ordered(items).stream().map(this::toPublic).toList();
    }

    // ------------------------------------------------------------------ helpers

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }

    private TestQuestion findOr404(String id) {
        return repository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new AppException(ErrorCode.TEST_QUESTION_NOT_FOUND));
    }

    private static int sectionIndex(TestQuestion item) {
        return SECTIONS.indexOf(item.getSection());
    }

    /** Section order, then sortOrder (stable). */
    private static List<TestQuestion> ordered(List<TestQuestion> items) {
        List<TestQuestion> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparingInt(TestQuestionServiceImpl::sectionIndex)
                .thenComparingLong(item -> item.getSortOrder() == null ? 0 : item.getSortOrder()));
        return sorted;
    }

    /** Active questions per test type and section, next to the brief's numbers. */
    private Map<String, Map<String, SectionCount>> sectionCounts() {
        List<TestQuestion> active = repository.findByDeletedAtIsNullOrderByInsertSeqAsc().stream()
                .filter(item -> Boolean.TRUE.equals(item.getIsActive())).toList();
        Map<String, Map<String, SectionCount>> out = new LinkedHashMap<>();
        for (String testType : Enums.TEST_TYPE.keySet()) {
            Map<String, Integer> expected = Enums.EXPECTED_QUESTION_COUNTS.get(testType);
            if (expected == null) continue;
            Map<String, SectionCount> sections = new LinkedHashMap<>();
            expected.forEach((section, count) -> sections.put(section, new SectionCount(count,
                    active.stream().filter(item -> section.equals(item.getSection()) && item.testTypeList().contains(testType)).count())));
            out.put(testType, sections);
        }
        return out;
    }

    private Fields build(JsonNode body, TestQuestion current) {
        List<ErrorDetail> errors = new ArrayList<>();
        JsonNode sectionNode = body.get("section");
        String section = sectionNode != null && sectionNode.isString() && Enums.TEST_SECTION.containsKey(sectionNode.stringValue()) ? sectionNode.stringValue() : null;
        if (section == null) errors.add(ErrorDetail.of("section", "REQUIRED", "Vui lòng chọn phần thi"));
        Set<String> types = new LinkedHashSet<>();
        JsonNode typesNode = body.get("testTypes");
        if (typesNode != null && typesNode.isArray()) {
            for (JsonNode type : typesNode) if (type.isString() && Enums.TEST_TYPE.containsKey(type.stringValue())) types.add(type.stringValue());
        }
        if (types.isEmpty()) errors.add(ErrorDetail.of("testTypes", "REQUIRED", "Chọn ít nhất một bài test"));
        // Reading and Writing are only part of PTE 43+.
        if (("READING".equals(section) || "WRITING".equals(section)) && types.stream().anyMatch(type -> !"PTE_43_PLUS".equals(type))) {
            errors.add(ErrorDetail.of("testTypes", "INVALID", "Reading và Writing chỉ có trong bài PTE 43+"));
        }
        String content = JsCoercion.text(body.get("content"));
        if (content.isEmpty()) errors.add(ErrorDetail.of("content", "REQUIRED", "Vui lòng nhập nội dung câu hỏi"));

        ArrayNode options = mapper.createArrayNode();
        Integer correctOptionIndex = null;
        if ("READING".equals(section)) {
            JsonNode given = body.get("options");
            for (int index = 0; index < 4; index++) options.add(JsCoercion.text(optionAt(given, index)));
            for (int index = 0; index < 4; index++) {
                if (options.get(index).stringValue().isEmpty()) errors.add(ErrorDetail.of("options[" + index + "]", "REQUIRED", "Câu Reading cần đủ 4 phương án"));
            }
            Double correct = JsCoercion.intOrNull(body.get("correctOptionIndex"), 0, 3);
            if (!JsCoercion.isInteger(correct)) errors.add(ErrorDetail.of("correctOptionIndex", "REQUIRED", "Chọn đáp án đúng"));
            correctOptionIndex = JsCoercion.toInteger(correct);
        }
        String audioUrl = null;
        if ("REPEAT_SENTENCE".equals(section) || "WRITE_FROM_DICTATION".equals(section)) {
            String given = JsCoercion.text(body.get("audioUrl"));
            audioUrl = given.isEmpty() ? null : given;
        }
        String code = JsCoercion.slice(JsCoercion.text(body.get("code")), 20);
        if (code.isEmpty() && current != null && current.getCode() != null) code = current.getCode();
        if (code.isEmpty()) code = nextCode(section);
        String finalCode = code;
        String currentId = current == null ? null : current.getId();
        if (repository.findByDeletedAtIsNullOrderByInsertSeqAsc().stream().anyMatch(item -> finalCode.equals(item.getCode()) && !item.getId().equals(currentId))) {
            errors.add(ErrorDetail.of("code", "TAKEN", "Mã " + code + " đã được dùng"));
        }
        if (!errors.isEmpty()) throw AppException.validation(errors);

        Double sortOrder = JsCoercion.intOrNull(body.get("sortOrder"), 0);
        Long order = JsCoercion.isInteger(sortOrder) ? JsCoercion.toLong(sortOrder)
                : current != null && Objects.equals(current.getSection(), section) ? current.getSortOrder() : nextSortOrder(section);
        JsonNode isActiveNode = body.get("isActive");
        boolean isActive = isActiveNode == null
                ? current == null || current.getIsActive() == null || current.getIsActive()
                : JsCoercion.truthy(isActiveNode);
        ArrayNode testTypes = mapper.createArrayNode();
        types.forEach(testTypes::add);
        return new Fields(code, section, testTypes, content, options, correctOptionIndex, audioUrl, order, isActive);
    }

    /** {@code body.options?.[index]}. */
    private static JsonNode optionAt(JsonNode options, int index) {
        if (options != null && options.isString()) {
            String value = options.stringValue();
            return index < value.length() ? StringNode.valueOf(String.valueOf(value.charAt(index))) : null;
        }
        return JsCoercion.prop(options, String.valueOf(index));
    }

    private String nextCode(String section) {
        String prefix = section == null ? "Q" : CODE_PREFIX.getOrDefault(section, "Q");
        Set<String> taken = new HashSet<>();
        for (TestQuestion item : repository.findAllByOrderByInsertSeqAsc()) taken.add(item.getCode());
        for (int n = 1; ; n++) if (!taken.contains(prefix + n)) return prefix + n;
    }

    private long nextSortOrder(String section) {
        long max = 0;
        for (TestQuestion item : repository.findByDeletedAtIsNullOrderByInsertSeqAsc()) {
            if (Objects.equals(item.getSection(), section)) max = Math.max(max, item.getSortOrder() == null ? 0 : item.getSortOrder());
        }
        return max + 1;
    }

    /** Whether a field that changes what a learner sees or how the answer is marked changes. */
    private static boolean contentChanged(Fields fields, TestQuestion item) {
        return !Objects.equals(fields.section(), item.getSection())
                || !Objects.equals(fields.testTypes(), item.getTestTypes())
                || !Objects.equals(fields.content(), item.getContent())
                || !Objects.equals(fields.options(), item.getOptions())
                || !Objects.equals(fields.correctOptionIndex(), item.getCorrectOptionIndex())
                || !Objects.equals(fields.audioUrl(), item.getAudioUrl());
    }

    private static void apply(TestQuestion item, Fields fields) {
        item.setCode(fields.code());
        item.setSection(fields.section());
        item.setTestTypes(fields.testTypes());
        item.setContent(fields.content());
        item.setOptions(fields.options());
        item.setCorrectOptionIndex(fields.correctOptionIndex());
        item.setAudioUrl(fields.audioUrl());
        item.setSortOrder(fields.sortOrder());
        item.setIsActive(fields.isActive());
    }

    private static TestQuestionAdminResponse toAdmin(TestQuestion item, Map<String, Long> counts) {
        long count = counts.getOrDefault(item.getId(), 0L);
        return new TestQuestionAdminResponse(item.getId(), item.getCode(), item.getSection(), item.getTestTypes(), item.getContent(),
                item.getOptions(), item.getCorrectOptionIndex(), item.getAudioUrl(), item.getSortOrder(), item.getIsActive(),
                Times.iso(item.getCreatedAt()), item.getCreatedBy(), Times.iso(item.getUpdatedAt()), item.getUpdatedBy(),
                Times.iso(item.getDeletedAt()), count, count > 0);
    }

    private TestQuestionPublicResponse toPublic(TestQuestion item) {
        return new TestQuestionPublicResponse(item.getId(), item.getCode(), item.getSection(), item.getTestTypes(), item.getContent(),
                item.getOptions(), item.getCorrectOptionIndex(), item.getAudioUrl(), item.getSortOrder(), item.getIsActive(),
                Times.iso(item.getCreatedAt()), Times.iso(item.getUpdatedAt()));
    }
}
