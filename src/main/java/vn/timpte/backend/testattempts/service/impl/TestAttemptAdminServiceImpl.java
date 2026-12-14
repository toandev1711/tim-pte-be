package vn.timpte.backend.testattempts.service.impl;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.common.enums.Enums;
import vn.timpte.backend.common.enums.PlacementRules;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.exception.ErrorDetail;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.common.response.PageResult;
import vn.timpte.backend.common.util.Csv;
import vn.timpte.backend.common.util.JsCoercion;
import vn.timpte.backend.common.util.Slugs;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.common.web.ListQuery;
import vn.timpte.backend.testattempts.dto.AttemptDeleted;
import vn.timpte.backend.testattempts.dto.AttemptDetail;
import vn.timpte.backend.testattempts.dto.AttemptListRow;
import vn.timpte.backend.testattempts.dto.AutoScore;
import vn.timpte.backend.testattempts.dto.BulkDeleteResult;
import vn.timpte.backend.testattempts.dto.EvaluationSaved;
import vn.timpte.backend.testattempts.dto.EvaluationView;
import vn.timpte.backend.testattempts.dto.Recommendations;
import vn.timpte.backend.testattempts.dto.ReportGenerated;
import vn.timpte.backend.testattempts.dto.ReportSent;
import vn.timpte.backend.testattempts.dto.RequestOrigin;
import vn.timpte.backend.testattempts.dto.ResultStatusChanged;
import vn.timpte.backend.testattempts.entity.TestAttempt;
import vn.timpte.backend.testattempts.entity.TestEvaluation;
import vn.timpte.backend.testattempts.repository.TestAttemptRepository;
import vn.timpte.backend.testattempts.repository.TestEvaluationRepository;
import vn.timpte.backend.testattempts.service.TestAttemptAdminService;
import vn.timpte.backend.testattempts.service.TestRecommendationService;
import vn.timpte.backend.undo.dto.UndoSnapshot;
import vn.timpte.backend.undo.dto.UndoTicket;
import vn.timpte.backend.undo.service.UndoService;

@Service
public class TestAttemptAdminServiceImpl implements TestAttemptAdminService {

    private static final String NAME = AttemptViews.NAME;
    private static final String EVALUATIONS = "testEvaluations";
    private static final List<String> GRADING_STATUSES = List.copyOf(Enums.GRADING_STATUS.keySet());
    private static final DateTimeFormatter TIME_VN = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    /** The evaluation fields a PUT builds (BR-28). */
    private record BuiltEvaluation(ObjectNode skillLevels, ObjectNode skillComments, Integer overallLevel, String levelSummary,
                                   String learningOrientation, ArrayNode recommendedCourses, JsonNode roadmap, String internalNote,
                                   boolean isRoadmapAgreed, Long quotedTuitionFee, String resultStatus) {
    }

    private final TestAttemptRepository attempts;
    private final TestEvaluationRepository evaluations;
    private final AttemptViews views;
    private final RecordingStore recordings;
    private final TestRecommendationService recommendations;
    private final UndoService undo;
    private final AuditService audit;

    public TestAttemptAdminServiceImpl(TestAttemptRepository attempts, TestEvaluationRepository evaluations, AttemptViews views,
                                       RecordingStore recordings, TestRecommendationService recommendations, UndoService undo, AuditService audit) {
        this.attempts = attempts;
        this.evaluations = evaluations;
        this.views = views;
        this.recordings = recordings;
        this.recommendations = recommendations;
        this.undo = undo;
        this.audit = audit;
    }

    // ------------------------------------------------------------------ reads

    @Override
    @Transactional(readOnly = true)
    public PageResult<AttemptListRow> list(Map<String, String> params) {
        ListQuery query = ListQuery.from(params, "createdAt:desc");
        List<AttemptListRow> matching = matching(params.get("keyword"));
        List<AttemptListRow> items = byStatus(matching, params.get("gradingStatus"));
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("gradingStatusCounts", countByGradingStatus(matching));
        return PageResult.of(query.sort(items, row -> row.sortValue(query.sortField())), query.page(), query.pageSize(), meta);
    }

    @Override
    @Transactional(readOnly = true)
    public AttemptDetail get(String id, RequestOrigin origin) {
        TestAttempt attempt = findOr404(id);
        List<AttemptViews.AnswerRow> rows = views.answersOf(attempt.getId());
        AutoScore autoScore = AttemptViews.autoScoreOf(attempt, rows);
        TestEvaluation evaluation = views.evaluationOf(attempt.getId());
        String base = views.webBaseOf(origin);
        AttemptViews.Due due = views.dueOf(attempt);
        String token = attempt.getReportToken();
        boolean hasToken = token != null && !token.isEmpty();
        Map<String, String> answersUrls = null;
        if (hasToken) {
            answersUrls = new LinkedHashMap<>();
            for (String skill : AttemptViews.skillsOf(attempt.getTestType())) answersUrls.put(skill, base + AttemptViews.answersPath(token, skill));
        }
        String pdf = attempt.getReportPdfUrl();
        return new AttemptDetail(attempt.getId(), attempt.getAttemptCode(), attempt.getFullName(), attempt.getPhoneNumber(), attempt.getHasConsent(),
                Times.iso(attempt.getConsentedAt()), Times.iso(attempt.getCreatedAt()), attempt.getStatus(), attempt.getTestType(),
                attempt.getTargetGroup(), Times.iso(attempt.getDeviceCheckedAt()), Times.iso(attempt.getSubmittedAt()), due.resultDueAt(),
                due.hoursRemaining(), due.isOverdue(), AttemptViews.gradingStatusOf(attempt), attempt.getResultChannel(), attempt.getResultEmail(),
                attempt.getLearningNeeds(), AttemptViews.needsValue(attempt, "targetScore"),
                rows.stream().map(row -> AttemptViews.answerView(row,
                        answer -> "/api/v1/admin/test-attempts/" + attempt.getId() + "/recordings/" + answer.getQuestionId())).toList(),
                autoScore,
                evaluation != null ? AttemptViews.evaluationView(evaluation) : views.draftEvaluation(attempt, autoScore),
                evaluation != null,
                token,
                hasToken ? base + AttemptViews.reportPath(token) : null,
                pdf != null && !pdf.isEmpty() ? base + pdf : null,
                answersUrls,
                Times.iso(attempt.getReportGeneratedAt()), Times.iso(attempt.getReportSentAt()), attempt.getReportSentBy());
    }

    @Override
    @Transactional(readOnly = true)
    public Recommendations recommendations(String id, String overallLevel) {
        TestAttempt attempt = findOr404(id);
        Double level = JsCoercion.intOrNull(overallLevel == null ? null : tools.jackson.databind.node.StringNode.valueOf(overallLevel), 1, 4);
        return recommendations.recommend(attempt.getTestType(), attempt.getLearningNeeds(), JsCoercion.toInteger(level));
    }

    @Override
    @Transactional(readOnly = true)
    public ResponseEntity<Resource> recording(String id, String questionId) {
        TestAttempt attempt = findOr404(id);
        return recordings.serve(attempt.getId(), questionId);
    }

    // ------------------------------------------------------------------ grading

    @Override
    @Transactional
    public EvaluationSaved saveEvaluation(String id, ObjectNode body, String actorId) {
        TestAttempt attempt = findOr404(id);
        requireSubmitted(attempt);
        TestEvaluation current = views.evaluationOf(attempt.getId());
        BuiltEvaluation built = buildEvaluation(attempt, body, current);
        Instant now = views.now();
        TestEvaluation evaluation;
        if (current != null) {
            Map<String, Object> before = current.snapshot();
            apply(current, built, actorId, now);
            EntityAudit.touched(current, actorId, now);
            evaluation = evaluations.save(current);
            audit.record(actorId, "UPDATE", EVALUATIONS, evaluation.getId(), before, evaluation.snapshot());
        } else {
            evaluation = new TestEvaluation();
            evaluation.setInsertSeq(evaluations.maxInsertSeq() + 1);
            evaluation.setAttemptId(attempt.getId());
            apply(evaluation, built, actorId, now);
            EntityAudit.created(evaluation, actorId, now);
            evaluations.save(evaluation);
            audit.record(actorId, "CREATE", EVALUATIONS, evaluation.getId(), null, evaluation.snapshot());
        }
        // §7.3: NOT_GRADED → GRADING; REPORT_SENT stays.
        if (!"REPORT_SENT".equals(attempt.getGradingStatus()) && !"GRADING".equals(attempt.getGradingStatus())) {
            Map<String, Object> before = attempt.snapshot();
            attempt.setGradingStatus("GRADING");
            EntityAudit.touched(attempt, actorId, now);
            attempts.save(attempt);
            audit.record(actorId, "UPDATE_GRADING_STATUS", NAME, attempt.getId(), before, attempt.snapshot());
        }
        return EvaluationSaved.of(AttemptViews.evaluationView(evaluation), AttemptViews.gradingStatusOf(attempt));
    }

    @Override
    @Transactional
    public ReportGenerated generateReport(String id, String actorId, RequestOrigin origin) {
        TestAttempt attempt = findOr404(id);
        checkReportable(attempt);
        Map<String, Object> before = attempt.snapshot();
        String reportToken = attempt.getReportToken() != null ? attempt.getReportToken() : AttemptTokens.newToken();
        Instant now = views.now();
        attempt.setReportToken(reportToken);
        attempt.setReportGeneratedAt(now);
        // No PDF service: the report page prints to PDF (docs/ADMIN.md).
        attempt.setReportPdfUrl(AttemptViews.reportPath(reportToken) + "&in=1");
        attempt.setGradingStatus("REPORT_SENT".equals(attempt.getGradingStatus()) ? "REPORT_SENT" : "GRADING");
        EntityAudit.touched(attempt, actorId, now);
        attempts.save(attempt);
        audit.record(actorId, "GENERATE_REPORT", NAME, attempt.getId(), before, attempt.snapshot());
        String base = views.webBaseOf(origin);
        return new ReportGenerated(reportToken, base + AttemptViews.reportPath(reportToken), base + attempt.getReportPdfUrl(),
                Times.iso(attempt.getReportGeneratedAt()), AttemptViews.gradingStatusOf(attempt));
    }

    @Override
    @Transactional
    public ReportSent markSent(String id, String actorId) {
        TestAttempt attempt = findOr404(id);
        requireSubmitted(attempt);
        if (attempt.getReportToken() == null || attempt.getReportToken().isEmpty()) throw new AppException(ErrorCode.REPORT_NOT_GENERATED);
        Map<String, Object> before = attempt.snapshot();
        Instant now = views.now();
        attempt.setGradingStatus("REPORT_SENT");
        attempt.setReportSentAt(now);
        attempt.setReportSentBy(actorId);
        EntityAudit.touched(attempt, actorId, now);
        attempts.save(attempt);
        audit.record(actorId, "MARK_REPORT_SENT", NAME, attempt.getId(), before, attempt.snapshot());
        return new ReportSent(attempt.getGradingStatus(), Times.iso(attempt.getReportSentAt()), attempt.getResultChannel());
    }

    @Override
    @Transactional
    public ResultStatusChanged setResultStatus(String id, ObjectNode body, String actorId) {
        TestAttempt attempt = findOr404(id);
        requireSubmitted(attempt);
        JsonNode given = body.get("resultStatus");
        String value = null;
        if (!JsCoercion.isNullish(given)) {
            if (!given.isString() || !Enums.RESULT_STATUS.containsKey(given.stringValue())) {
                throw AppException.validation(List.of(ErrorDetail.of("resultStatus", "INVALID", "Trạng thái trả kết quả không hợp lệ")));
            }
            value = given.stringValue();
        }
        TestEvaluation evaluation = ensureEvaluation(attempt, actorId);
        Map<String, Object> before = evaluation.snapshot();
        evaluation.setResultStatus(value);
        EntityAudit.touched(evaluation, actorId, views.now());
        evaluations.save(evaluation);
        audit.record(actorId, "UPDATE_RESULT_STATUS", EVALUATIONS, evaluation.getId(), before, evaluation.snapshot());
        return new ResultStatusChanged(evaluation.getResultStatus());
    }

    // ------------------------------------------------------------------ delete, export

    @Override
    @Transactional
    public AttemptDeleted delete(String id, String actorId) {
        TestAttempt attempt = findOr404(id);
        Map<String, Object> before = attempt.snapshot();
        EntityAudit.softDeleted(attempt, actorId, views.now());
        attempts.save(attempt);
        audit.record(actorId, "DELETE", NAME, attempt.getId(), before, attempt.snapshot());
        return new AttemptDeleted(attempt.getId());
    }

    @Override
    @Transactional
    public BulkDeleteResult bulkDelete(ObjectNode body, String actorId) {
        List<String> ids = idsOf(body);
        List<TestAttempt> found = new ArrayList<>();
        for (String id : ids) attempts.findByIdAndDeletedAtIsNull(id).ifPresent(found::add);
        List<UndoSnapshot> snapshots = new ArrayList<>();
        for (TestAttempt attempt : found) {
            Map<String, Object> values = new HashMap<>();
            values.put("deletedAt", Times.iso(attempt.getDeletedAt()));
            snapshots.add(new UndoSnapshot(attempt.getId(), values));
        }
        UndoTicket ticket = undo.remember(NAME, snapshots);
        for (TestAttempt attempt : found) {
            EntityAudit.softDeleted(attempt, actorId, views.now());
            attempts.save(attempt);
            audit.record(actorId, "BULK_DELETE", NAME, attempt.getId(), null, null);
        }
        Set<String> affected = new LinkedHashSet<>();
        found.forEach(attempt -> affected.add(attempt.getId()));
        return new BulkDeleteResult(List.copyOf(affected), ids.stream().filter(id -> !affected.contains(id)).toList(), ticket.undoToken(), ticket.undoExpiresAt());
    }

    @Override
    @Transactional(readOnly = true)
    public ResponseEntity<byte[]> export(ObjectNode body) {
        JsonNode ids = body.get("ids");
        List<AttemptListRow> rows = new ArrayList<>();
        if (ids != null && ids.isArray() && !ids.isEmpty()) {
            Map<String, TestEvaluation> byAttempt = views.evaluationsByAttempt();
            for (JsonNode id : ids) {
                if (!id.isString()) continue;
                attempts.findByIdAndDeletedAtIsNull(id.stringValue()).ifPresent(attempt -> rows.add(views.listRow(attempt, byAttempt.get(attempt.getId()))));
            }
        } else {
            Map<String, String> filter = new LinkedHashMap<>();
            JsonNode given = body.get("filter");
            if (given != null && given.isObject()) {
                for (Map.Entry<String, JsonNode> entry : given.properties()) {
                    if (JsCoercion.truthy(entry.getValue())) filter.putIfAbsent(entry.getKey(), JsCoercion.string(entry.getValue()));
                }
            }
            List<AttemptListRow> items = byStatus(matching(filter.get("keyword")), filter.get("gradingStatus"));
            ListQuery newestFirst = new ListQuery(1, 10, "createdAt", true, "");
            rows.addAll(newestFirst.sort(items, AttemptListRow::createdAt));
        }
        List<List<?>> lines = rows.stream().<List<?>>map(row -> List.of(
                nullToEmpty(row.attemptCode()), nullToEmpty(row.fullName()), nullToEmpty(row.phoneNumber()),
                Enums.labelOf(Enums.TEST_TYPE, row.testType()), target(row),
                Enums.labelOf(Enums.GRADING_STATUS, row.gradingStatus()), Enums.labelOf(Enums.RESULT_STATUS, row.resultStatus()),
                timeVn(row.createdAt()))).toList();
        return Csv.download("kiem-tra-dau-vao.csv", List.of("Mã", "Họ tên", "SĐT", "Bài test", "Target", "Xử lý", "Trả kết quả", "Ngày test"), lines);
    }

    // ------------------------------------------------------------------ helpers

    private TestAttempt findOr404(String id) {
        return attempts.findByIdAndDeletedAtIsNull(id).orElseThrow(AttemptViews::attemptNotFound);
    }

    private static void requireSubmitted(TestAttempt attempt) {
        if (!"SUBMITTED".equals(attempt.getStatus())) throw new AppException(ErrorCode.ATTEMPT_NOT_SUBMITTED);
    }

    /** Rows of the live attempts whose name, phone or code contains the keyword. */
    private List<AttemptListRow> matching(String keyword) {
        String wanted = Slugs.searchable(keyword == null ? "" : keyword);
        Map<String, TestEvaluation> byAttempt = views.evaluationsByAttempt();
        List<AttemptListRow> rows = new ArrayList<>();
        for (TestAttempt attempt : attempts.findByDeletedAtIsNullOrderByInsertSeqAsc()) {
            AttemptListRow row = views.listRow(attempt, byAttempt.get(attempt.getId()));
            if (wanted.isEmpty() || Slugs.searchable(row.fullName() + " " + row.phoneNumber() + " " + row.attemptCode()).contains(wanted)) rows.add(row);
        }
        return rows;
    }

    private static List<AttemptListRow> byStatus(List<AttemptListRow> rows, String status) {
        if (status == null || !GRADING_STATUSES.contains(status)) return rows;
        return rows.stream().filter(row -> status.equals(row.gradingStatus())).toList();
    }

    /** Counts per grading status, plus ALL. */
    private static Map<String, Long> countByGradingStatus(List<AttemptListRow> rows) {
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("ALL", (long) rows.size());
        for (String status : GRADING_STATUSES) counts.put(status, 0L);
        for (AttemptListRow row : rows) counts.merge(String.valueOf(row.gradingStatus()), 1L, Long::sum);
        return counts;
    }

    /** {@code ids} of a bulk request: a non-empty array of strings (duplicates dropped). */
    private static List<String> idsOf(JsonNode body) {
        JsonNode ids = body.get("ids");
        boolean valid = ids != null && ids.isArray() && !ids.isEmpty();
        if (valid) for (JsonNode id : ids) if (!id.isString()) valid = false;
        if (!valid) throw new AppException(ErrorCode.VALIDATION_FAILED, "Chưa chọn mục nào.", List.of(ErrorDetail.of("ids", "REQUIRED")));
        Set<String> unique = new LinkedHashSet<>();
        for (JsonNode id : ids) unique.add(id.stringValue());
        return List.copyOf(unique);
    }

    /** BR-29 */
    private TestEvaluation checkReportable(TestAttempt attempt) {
        requireSubmitted(attempt);
        TestEvaluation evaluation = views.evaluationOf(attempt.getId());
        JsonNode levels = evaluation == null ? null : evaluation.getSkillLevels();
        List<String> missing = AttemptViews.skillsOf(attempt.getTestType()).stream().filter(key -> !JsCoercion.truthy(JsCoercion.prop(levels, key))).toList();
        List<ErrorDetail> details = new ArrayList<>();
        missing.forEach(key -> details.add(ErrorDetail.of("skillLevels." + key, "REQUIRED")));
        boolean hasOverall = evaluation != null && evaluation.getOverallLevel() != null && evaluation.getOverallLevel() != 0;
        if (!hasOverall) details.add(ErrorDetail.of("overallLevel", "REQUIRED"));
        if (!details.isEmpty()) {
            List<String> names = new ArrayList<>();
            missing.forEach(key -> names.add(key.substring(0, 1).toUpperCase(Locale.ROOT) + key.substring(1)));
            if (!hasOverall) names.add("Tổng kết trình độ");
            throw new AppException(ErrorCode.EVALUATION_INCOMPLETE, "Cần chọn Level cho " + String.join(", ", names), details);
        }
        JsonNode courses = evaluation.getRecommendedCourses();
        boolean hasCourses = courses != null && ((courses.isArray() && !courses.isEmpty()) || (courses.isString() && !courses.stringValue().isEmpty()));
        if (!hasCourses) {
            throw new AppException(ErrorCode.COURSE_RECOMMENDATION_REQUIRED, "Chọn ít nhất 1 khóa học đề xuất trước khi xuất báo cáo.",
                    List.of(ErrorDetail.of("recommendedCourses", "REQUIRED")));
        }
        return evaluation;
    }

    /** The evaluation record, created from the draft the first time it is needed (no audit entry, like the original). */
    private TestEvaluation ensureEvaluation(TestAttempt attempt, String actorId) {
        TestEvaluation current = views.evaluationOf(attempt.getId());
        if (current != null) return current;
        EvaluationView draft = views.draftEvaluation(attempt, AttemptViews.autoScoreOf(attempt, views.answersOf(attempt.getId())));
        TestEvaluation evaluation = new TestEvaluation();
        evaluation.setInsertSeq(evaluations.maxInsertSeq() + 1);
        evaluation.setAttemptId(attempt.getId());
        AttemptViews.applyView(evaluation, draft, null);
        EntityAudit.created(evaluation, actorId, views.now());
        return evaluations.save(evaluation);
    }

    /** PUT /evaluation body → stored fields (BR-28). */
    private BuiltEvaluation buildEvaluation(TestAttempt attempt, JsonNode body, TestEvaluation current) {
        List<ErrorDetail> errors = new ArrayList<>();
        List<String> skills = AttemptViews.skillsOf(attempt.getTestType());
        ObjectNode skillLevels = views.mapper().createObjectNode();
        ObjectNode skillComments = views.mapper().createObjectNode();
        JsonNode givenLevels = body.get("skillLevels");
        for (String key : AttemptViews.SKILL_KEYS) {
            Integer level = skills.contains(key) ? level(JsCoercion.prop(givenLevels, key), "skillLevels." + key, errors) : null;
            if (level == null) skillLevels.putNull(key);
            else skillLevels.put(key, level);
        }
        JsonNode givenComments = body.get("skillComments");
        for (String key : AttemptViews.SKILL_KEYS) {
            skillComments.put(key, skills.contains(key) ? JsCoercion.slice(JsCoercion.text(JsCoercion.prop(givenComments, key)), 5000) : "");
        }
        Integer overallLevel = level(body.get("overallLevel"), "overallLevel", errors);

        JsonNode pickedNode = body.get("recommendedCourses");
        List<JsonNode> picked = new ArrayList<>();
        if (pickedNode != null && pickedNode.isArray()) pickedNode.forEach(picked::add);
        if (picked.size() > PlacementRules.MAX_RECOMMENDED_COURSES) {
            throw new AppException(ErrorCode.TOO_MANY_COURSES, "Chỉ chọn tối đa " + PlacementRules.MAX_RECOMMENDED_COURSES + " khóa học.",
                    List.of(ErrorDetail.of("recommendedCourses", "TOO_MANY_COURSES")));
        }
        Recommendations suggestions = recommendations.recommend(attempt.getTestType(), attempt.getLearningNeeds(), overallLevel);
        Set<String> seen = new HashSet<>();
        ArrayNode recommendedCourses = views.mapper().createArrayNode();
        for (int index = 0; index < picked.size(); index++) {
            JsonNode item = picked.get(index);
            String field = "recommendedCourses[" + index + "]";
            String courseKey = JsCoercion.text(JsCoercion.prop(item, "courseKey"));
            JsonNode mode = JsCoercion.prop(item, "classMode");
            String classMode = mode != null && mode.isString() && Enums.CLASS_MODE.containsKey(mode.stringValue()) ? mode.stringValue() : null;
            if (classMode == null) errors.add(ErrorDetail.of(field, "REQUIRED", "Chọn Lớp nhóm hoặc Lớp 1-1"));
            if (!seen.add(courseKey)) {
                errors.add(ErrorDetail.of(field, "DUPLICATE", "Khóa học bị chọn trùng"));
                continue;
            }
            // A course chosen earlier keeps its snapshot, so the report does not change with the table.
            JsonNode kept = keptCourse(current, courseKey, classMode);
            if (kept != null) {
                recommendedCourses.add(kept.deepCopy());
                continue;
            }
            Recommendations.CourseSuggestion rule = suggestions.courses().stream()
                    .filter(course -> course.courseKey() != null && course.courseKey().isString() && course.courseKey().stringValue().equals(courseKey))
                    .findFirst().orElse(null);
            if (rule == null) {
                errors.add(ErrorDetail.of(field, "INVALID", "Khóa học không nằm trong danh sách phù hợp với level và Target"));
                continue;
            }
            boolean group = "GROUP".equals(classMode);
            JsonNode durationText = group ? rule.groupDurationText() : rule.oneOnOneDurationText();
            if (classMode != null && !JsCoercion.truthy(durationText)) {
                errors.add(ErrorDetail.of(field, "INVALID", "Khóa này chưa có " + Enums.CLASS_MODE.get(classMode)));
                continue;
            }
            ObjectNode course = views.mapper().createObjectNode();
            course.put("courseKey", courseKey);
            course.set("courseName", AttemptViews.orNull(rule.courseName()));
            course.put("classMode", classMode);
            course.set("durationText", AttemptViews.orNull(durationText));
            course.set("sessionsText", AttemptViews.orNull(group ? rule.groupSessionsText() : rule.oneOnOneSessionsText()));
            course.set("description", AttemptViews.orNull(rule.description()));
            recommendedCourses.add(course);
        }

        JsonNode feeNode = body.get("quotedTuitionFee");
        Long fee = null;
        if (!(JsCoercion.isNullish(feeNode) || (feeNode.isString() && feeNode.stringValue().isEmpty()))) {
            String digits = JsCoercion.string(feeNode).replaceAll("\\D", "");
            if (JsCoercion.isSafeDigits(digits)) fee = Long.parseLong(digits.replaceFirst("^0+(?=.)", ""));
            else errors.add(ErrorDetail.of("quotedTuitionFee", "OUT_OF_RANGE", "Học phí là số tiền VND"));
        }
        if (!errors.isEmpty()) throw AppException.validation(errors);

        JsonNode roadmap = suggestions.roadmap() == null ? null : views.mapper().valueToTree(suggestions.roadmap());
        return new BuiltEvaluation(skillLevels, skillComments, overallLevel,
                JsCoercion.slice(JsCoercion.text(body.get("levelSummary")), 5000),
                JsCoercion.slice(JsCoercion.text(body.get("learningOrientation")), 5000),
                recommendedCourses, roadmap,
                JsCoercion.slice(JsCoercion.text(body.get("internalNote")), 2000),
                JsCoercion.truthy(body.get("isRoadmapAgreed")), fee,
                current == null ? null : current.getResultStatus());
    }

    /** A level 1–4, null when not given; a wrong value adds OUT_OF_RANGE. */
    private static Integer level(JsonNode value, String field, List<ErrorDetail> errors) {
        Double parsed = JsCoercion.intOrNull(value, 1, 4);
        if (parsed != null && parsed.isNaN()) errors.add(ErrorDetail.of(field, "OUT_OF_RANGE", "Level từ 1 đến 4"));
        return JsCoercion.toInteger(parsed);
    }

    private static JsonNode keptCourse(TestEvaluation current, String courseKey, String classMode) {
        JsonNode courses = current == null ? null : current.getRecommendedCourses();
        if (courses == null || !courses.isArray()) return null;
        for (JsonNode course : courses) {
            JsonNode key = course.get("courseKey");
            JsonNode mode = course.get("classMode");
            boolean sameKey = key != null && key.isString() && key.stringValue().equals(courseKey);
            boolean sameMode = classMode == null ? mode != null && mode.isNull() : mode != null && mode.isString() && mode.stringValue().equals(classMode);
            if (sameKey && sameMode) return course;
        }
        return null;
    }

    private static void apply(TestEvaluation target, BuiltEvaluation built, String actorId, Instant gradedAt) {
        target.setSkillLevels(built.skillLevels());
        target.setSkillComments(built.skillComments());
        target.setOverallLevel(built.overallLevel());
        target.setLevelSummary(built.levelSummary());
        target.setLearningOrientation(built.learningOrientation());
        target.setRecommendedCourses(built.recommendedCourses());
        target.setRoadmap(built.roadmap());
        target.setInternalNote(built.internalNote());
        target.setIsRoadmapAgreed(built.isRoadmapAgreed());
        target.setQuotedTuitionFee(built.quotedTuitionFee());
        target.setResultStatus(built.resultStatus());
        target.setGradedBy(actorId);
        target.setGradedAt(gradedAt);
    }

    /** The CSV's Target column: the learner's target score, else the target group's label. */
    private static String target(AttemptListRow row) {
        if (row.targetScore() != null && !row.targetScore().isNull()) return JsCoercion.string(row.targetScore());
        return Enums.labelOf(Enums.TARGET_GROUP, row.targetGroup());
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /** "HH:mm dd/MM/yyyy" in Vietnam time, like Intl.DateTimeFormat('vi-VN'). */
    private static String timeVn(String iso) {
        Instant instant = iso == null ? null : Times.parse(iso);
        return instant == null ? "" : TIME_VN.format(instant);
    }
}
