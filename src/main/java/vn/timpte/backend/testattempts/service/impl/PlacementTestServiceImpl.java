package vn.timpte.backend.testattempts.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.common.enums.Enums;
import vn.timpte.backend.common.enums.PlacementRules;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.exception.ErrorDetail;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.common.util.JsCoercion;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.testattempts.dto.AnswerSaved;
import vn.timpte.backend.testattempts.dto.AnswerUpload;
import vn.timpte.backend.testattempts.dto.AttemptCreated;
import vn.timpte.backend.testattempts.dto.GuestAttemptView;
import vn.timpte.backend.testattempts.dto.PublicQuestionView;
import vn.timpte.backend.testattempts.dto.PublicReport;
import vn.timpte.backend.testattempts.dto.ReportAnswers;
import vn.timpte.backend.testattempts.entity.TestAnswer;
import vn.timpte.backend.testattempts.entity.TestAttempt;
import vn.timpte.backend.testattempts.entity.TestEvaluation;
import vn.timpte.backend.testattempts.repository.TestAnswerRepository;
import vn.timpte.backend.testattempts.repository.TestAttemptRepository;
import vn.timpte.backend.testattempts.service.PlacementTestService;
import vn.timpte.backend.testquestions.dto.QuestionRef;
import vn.timpte.backend.testquestions.service.TestQuestionLookupService;

@Service
public class PlacementTestServiceImpl implements PlacementTestService {

    private static final String NAME = AttemptViews.NAME;
    private static final Pattern PHONE = Pattern.compile("0\\d{9}");
    private static final Pattern EMAIL = Pattern.compile("[^" + JsCoercion.JS_SPACE + "@]+@[^" + JsCoercion.JS_SPACE + "@]+\\.[^" + JsCoercion.JS_SPACE + "@]{2,}");
    private static final String DISCLAIMER = "Kết quả là đánh giá học thuật về năng lực hiện tại, không phải cam kết đạt Target.";

    private final TestAttemptRepository attempts;
    private final TestAnswerRepository answers;
    private final TestQuestionLookupService questions;
    private final AttemptViews views;
    private final RecordingStore recordings;
    private final AuditService audit;

    public PlacementTestServiceImpl(TestAttemptRepository attempts, TestAnswerRepository answers, TestQuestionLookupService questions,
                                    AttemptViews views, RecordingStore recordings, AuditService audit) {
        this.attempts = attempts;
        this.answers = answers;
        this.questions = questions;
        this.views = views;
        this.recordings = recordings;
        this.audit = audit;
    }

    @Override
    @Transactional
    public AttemptCreated create(ObjectNode body) {
        List<ErrorDetail> errors = new ArrayList<>();
        String fullName = JsCoercion.slice(JsCoercion.text(body.get("fullName")), 100);
        JsonNode phone = body.get("phoneNumber");
        String phoneNumber = JsCoercion.removeSpaces(JsCoercion.isNullish(phone) ? "" : JsCoercion.string(phone));
        if (fullName.isEmpty()) errors.add(ErrorDetail.of("fullName", "REQUIRED", "Vui lòng nhập họ và tên"));
        if (!PHONE.matcher(phoneNumber).matches()) errors.add(ErrorDetail.of("phoneNumber", "INVALID_PHONE_NUMBER", "Số điện thoại gồm 10 số, bắt đầu bằng 0"));
        if (!errors.isEmpty()) throw AppException.validation(errors);
        // BR-20
        JsonNode consent = body.get("hasConsent");
        if (consent == null || !consent.isBoolean() || !consent.booleanValue()) {
            throw new AppException(ErrorCode.CONSENT_REQUIRED, "Vui lòng đồng ý để tiếp tục", List.of(ErrorDetail.of("hasConsent", "MUST_BE_TRUE")));
        }
        String accessToken = AttemptTokens.newToken();
        Instant now = views.now();
        TestAttempt attempt = new TestAttempt();
        attempt.setInsertSeq(attempts.maxInsertSeq() + 1);
        attempt.setAttemptCode(newAttemptCode());
        attempt.setFullName(fullName);
        attempt.setPhoneNumber(phoneNumber);
        attempt.setHasConsent(true);
        attempt.setConsentedAt(now);
        attempt.setStatus("INFO");
        attempt.setResultChannel("ZALO");
        attempt.setAccessTokenHash(AttemptTokens.hash(accessToken));
        EntityAudit.created(attempt, null, now);
        attempts.save(attempt);
        audit.record(null, "CREATE", NAME, attempt.getId(), null, Map.of("attemptCode", attempt.getAttemptCode()));
        return new AttemptCreated(attempt.getId(), attempt.getAttemptCode(), accessToken, attempt.getStatus());
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicQuestionView> questions(String id, String accessToken) {
        TestAttempt attempt = attemptForGuest(id, accessToken);
        requireTestType(attempt);
        List<QuestionRef> active = new ArrayList<>(questions.live().stream()
                .filter(question -> question.isActive() && question.testTypes().contains(attempt.getTestType())).toList());
        active.sort(Comparator.<QuestionRef>comparingInt(question -> AttemptViews.SECTION_ORDER.indexOf(question.section()))
                .thenComparingLong(question -> question.sortOrder() == null ? 0 : question.sortOrder()));
        return active.stream().map(question -> new PublicQuestionView(question.id(), question.code(), question.section(), question.content(),
                question.options(), question.audioUrl(), question.sortOrder())).toList();
    }

    @Override
    @Transactional
    public GuestAttemptView update(String id, String accessToken, ObjectNode body) {
        TestAttempt attempt = attemptForGuest(id, accessToken);
        Map<String, Runnable> changes = new LinkedHashMap<>();
        List<ErrorDetail> errors = new ArrayList<>();
        // BR-21: after submitting only the needs form and the result channel change.
        if (body.has("testType") || body.has("targetGroup") || body.has("fullName") || body.has("phoneNumber")) refuseAfterSubmit(attempt);
        if (body.has("testType")) {
            JsonNode testType = body.get("testType");
            if (!isKey(Enums.TEST_TYPE, testType)) {
                errors.add(ErrorDetail.of("testType", "INVALID", "Bài test không hợp lệ"));
            } else if (!testType.stringValue().equals(attempt.getTestType())) {
                if (answers.existsByAttemptIdAndDeletedAtIsNull(attempt.getId())) {
                    throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION, "Đã bắt đầu làm bài nên không đổi được bài test.");
                }
                changes.put("testType", () -> attempt.setTestType(testType.stringValue()));
                if ("INFO".equals(attempt.getStatus())) changes.put("status", () -> attempt.setStatus("IN_PROGRESS"));
            }
        }
        if (body.has("targetGroup")) {
            JsonNode targetGroup = body.get("targetGroup");
            if (!isKey(Enums.TARGET_GROUP, targetGroup)) errors.add(ErrorDetail.of("targetGroup", "INVALID", "Nhóm target không hợp lệ"));
            else changes.put("targetGroup", () -> attempt.setTargetGroup(targetGroup.stringValue()));
        }
        if (body.has("fullName")) {
            String fullName = JsCoercion.slice(JsCoercion.text(body.get("fullName")), 100);
            if (fullName.isEmpty()) errors.add(ErrorDetail.of("fullName", "REQUIRED", "Vui lòng nhập họ và tên"));
            else changes.put("fullName", () -> attempt.setFullName(fullName));
        }
        if (body.has("phoneNumber")) {
            String phoneNumber = JsCoercion.removeSpaces(JsCoercion.string(body.get("phoneNumber")));
            if (!PHONE.matcher(phoneNumber).matches()) errors.add(ErrorDetail.of("phoneNumber", "INVALID_PHONE_NUMBER", "Số điện thoại gồm 10 số, bắt đầu bằng 0"));
            else changes.put("phoneNumber", () -> attempt.setPhoneNumber(phoneNumber));
        }
        if (JsCoercion.truthy(body.get("deviceCheckedAt")) && attempt.getDeviceCheckedAt() == null) {
            changes.put("deviceCheckedAt", () -> attempt.setDeviceCheckedAt(views.now()));
        }
        // BR-35
        if (body.has("resultChannel")) {
            JsonNode channel = body.get("resultChannel");
            if (!isKey(Enums.RESULT_CHANNEL, channel)) {
                errors.add(ErrorDetail.of("resultChannel", "INVALID", "Kênh nhận kết quả không hợp lệ"));
            } else if ("GMAIL".equals(channel.stringValue())) {
                String email = JsCoercion.slice(JsCoercion.text(body.get("resultEmail")).toLowerCase(Locale.ROOT), 150);
                if (!EMAIL.matcher(email).matches()) {
                    errors.add(ErrorDetail.of("resultEmail", "INVALID_EMAIL", "Địa chỉ email chưa đúng định dạng"));
                } else {
                    changes.put("resultChannel", () -> attempt.setResultChannel("GMAIL"));
                    changes.put("resultEmail", () -> attempt.setResultEmail(email));
                }
            } else {
                changes.put("resultChannel", () -> attempt.setResultChannel("ZALO"));
                changes.put("resultEmail", () -> attempt.setResultEmail(null));
            }
        }
        if (!errors.isEmpty()) throw AppException.validation(errors);
        if (body.has("learningNeeds")) {
            ObjectNode needs = buildNeeds(body.get("learningNeeds"));
            changes.put("learningNeeds", () -> attempt.setLearningNeeds(needs));
        }
        if (!changes.isEmpty()) {
            changes.values().forEach(Runnable::run);
            EntityAudit.touched(attempt, null, views.now());
            attempts.save(attempt);
        }
        return guestView(attempt);
    }

    @Override
    @Transactional
    public AnswerSaved saveAnswer(String id, String accessToken, String questionId, Supplier<AnswerUpload> body) {
        TestAttempt attempt = attemptForGuest(id, accessToken);
        refuseAfterSubmit(attempt);
        requireTestType(attempt);
        QuestionRef question = questions.findLive(questionId).orElse(null);
        if (question == null || !question.testTypes().contains(attempt.getTestType())) {
            throw AppException.validation(List.of(ErrorDetail.of("questionId", "INVALID", "Câu hỏi không thuộc bài test này")));
        }
        AnswerUpload upload = body.get();
        ObjectNode fields = upload.fields();
        String section = question.section();

        String textAnswer = null;
        Integer selectedOptionIndex = null;
        int listenCount = 0;
        String audioUrl = null;
        String audioPath = null;
        Integer recordingAttempt = null;
        boolean hasMicError = false;
        Long durationMs = JsCoercion.toLong(JsCoercion.intOrNull(fields.get("durationMs"), 0));
        if ("WRITE_FROM_DICTATION".equals(section) || "WRITING".equals(section)) {
            JsonNode given = fields.get("textAnswer");
            textAnswer = JsCoercion.slice(JsCoercion.isNullish(given) ? "" : JsCoercion.string(given), 5000);
        }
        if ("WRITE_FROM_DICTATION".equals(section)) {
            Double listens = JsCoercion.intOrNull(fields.get("listenCount"), 0);
            long count = JsCoercion.isInteger(listens) ? listens.longValue() : 0;
            // BR-33
            Integer limit = PlacementRules.WFD_LISTEN_LIMIT.get(attempt.getTestType());
            if (limit != null && count > limit) {
                throw new AppException(ErrorCode.LISTEN_LIMIT_EXCEEDED, "Vượt quá số lượt nghe cho phép.",
                        List.of(ErrorDetail.of("listenCount", "LISTEN_LIMIT_EXCEEDED")));
            }
            listenCount = (int) count;
        }
        if ("READING".equals(section)) selectedOptionIndex = JsCoercion.toInteger(JsCoercion.intOrNull(fields.get("selectedOptionIndex"), 0, 3));
        if ("READ_ALOUD".equals(section) || "REPEAT_SENTENCE".equals(section)) {
            JsonNode mic = fields.get("hasMicError");
            hasMicError = mic != null && ((mic.isBoolean() && mic.booleanValue()) || (mic.isString() && "true".equals(mic.stringValue())));
            recordingAttempt = JsCoercion.toInteger(JsCoercion.intOrNull(fields.get("recordingAttempt"), 1, 2));
            if (upload.audio() != null) {
                audioPath = recordings.save(attempt.getId(), question.id(), upload.audio());
                audioUrl = "/api/v1/admin/test-attempts/" + attempt.getId() + "/recordings/" + question.id();
            }
        }

        Instant now = views.now();
        TestAnswer saved = answers.findFirstByAttemptIdAndQuestionIdAndDeletedAtIsNullOrderByInsertSeqAsc(attempt.getId(), question.id()).orElse(null);
        if (saved == null) {
            saved = new TestAnswer();
            saved.setInsertSeq(answers.maxInsertSeq() + 1);
            EntityAudit.created(saved, null, now);
        } else {
            EntityAudit.touched(saved, null, now);
        }
        saved.setAttemptId(attempt.getId());
        saved.setQuestionId(question.id());
        saved.setSection(section);
        saved.setTextAnswer(textAnswer);
        saved.setSelectedOptionIndex(selectedOptionIndex);
        saved.setListenCount(listenCount);
        saved.setDurationMs(durationMs);
        saved.setAudioUrl(audioUrl);
        saved.setAudioPath(audioPath);
        saved.setRecordingAttempt(recordingAttempt);
        saved.setHasMicError(hasMicError);
        answers.save(saved);
        if ("INFO".equals(attempt.getStatus())) {
            attempt.setStatus("IN_PROGRESS");
            EntityAudit.touched(attempt, null, now);
            attempts.save(attempt);
        }
        return new AnswerSaved(saved.getQuestionId(), saved.getSection(), audioPath != null && !audioPath.isEmpty(), Times.iso(saved.getUpdatedAt()));
    }

    @Override
    @Transactional
    public GuestAttemptView submit(String id, String accessToken) {
        TestAttempt attempt = attemptForGuest(id, accessToken);
        refuseAfterSubmit(attempt);
        requireTestType(attempt);
        Instant now = views.now();
        attempt.setStatus("SUBMITTED");
        attempt.setSubmittedAt(now);
        attempt.setGradingStatus("NOT_GRADED");
        EntityAudit.touched(attempt, null, now);
        attempts.save(attempt);
        audit.record(null, "SUBMIT", NAME, attempt.getId(), null, Map.of("status", "SUBMITTED"));
        return guestView(attempt);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicReport report(String token) {
        TestAttempt attempt = reportAttempt(token);
        TestEvaluation evaluation = views.evaluationOf(attempt.getId());
        JsonNode levels = evaluation == null ? null : evaluation.getSkillLevels();
        JsonNode comments = evaluation == null ? null : evaluation.getSkillComments();
        List<PublicReport.Skill> skills = AttemptViews.skillsOf(attempt.getTestType()).stream().map(skill -> {
            JsonNode level = JsCoercion.prop(levels, skill);
            JsonNode comment = JsCoercion.prop(comments, skill);
            return new PublicReport.Skill(skill.toUpperCase(Locale.ROOT), JsCoercion.isNullish(level) ? null : level,
                    JsCoercion.isNullish(comment) ? tools.jackson.databind.node.StringNode.valueOf("") : comment,
                    AttemptViews.answersPath(attempt.getReportToken(), skill));
        }).toList();
        return new PublicReport(attempt.getAttemptCode(), attempt.getFullName(), Times.iso(attempt.getReportGeneratedAt()), attempt.getTestType(),
                attempt.getTargetGroup(), AttemptViews.needsValue(attempt, "targetScore"), AttemptViews.needsValue(attempt, "targetScore"),
                AttemptViews.needsValue(attempt, "studyPurpose"), AttemptViews.needsValue(attempt, "examTimeframe"), skills,
                evaluation == null ? null : evaluation.getOverallLevel(),
                evaluation == null || evaluation.getLevelSummary() == null ? "" : evaluation.getLevelSummary(),
                evaluation == null || evaluation.getLearningOrientation() == null ? "" : evaluation.getLearningOrientation(),
                evaluation == null || evaluation.getRecommendedCourses() == null ? AttemptViews.emptyArray() : evaluation.getRecommendedCourses(),
                evaluation == null ? null : evaluation.getRoadmap(),
                DISCLAIMER);
    }

    @Override
    @Transactional(readOnly = true)
    public ReportAnswers reportAnswers(String token, String skill) {
        TestAttempt attempt = reportAttempt(token);
        String wanted = (skill == null ? "" : skill).toLowerCase(Locale.ROOT);
        if (!AttemptViews.skillsOf(attempt.getTestType()).contains(wanted)) {
            throw AppException.validation(List.of(ErrorDetail.of("skill", "INVALID", "Kỹ năng không có trong bài test")));
        }
        String upper = wanted.toUpperCase(Locale.ROOT);
        String reportToken = attempt.getReportToken();
        return new ReportAnswers(attempt.getAttemptCode(), attempt.getFullName(), attempt.getTestType(), upper,
                views.answersOf(attempt.getId()).stream()
                        .filter(row -> upper.equals(AttemptViews.SECTION_SKILL.get(row.answer().getSection() == null ? "" : row.answer().getSection())))
                        .map(row -> AttemptViews.answerView(row, answer -> "/api/v1/public/test-reports/" + reportToken + "/recordings/" + answer.getQuestionId()))
                        .toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ResponseEntity<Resource> reportRecording(String token, String questionId) {
        TestAttempt attempt = reportAttempt(token);
        return recordings.serve(attempt.getId(), questionId);
    }

    // ------------------------------------------------------------------ helpers

    /** The attempt of a public request, only with the token issued when it was created. */
    private TestAttempt attemptForGuest(String id, String accessToken) {
        TestAttempt attempt = attempts.findByIdAndDeletedAtIsNull(id).orElse(null);
        if (attempt == null || !AttemptTokens.matches(attempt.getAccessTokenHash(), accessToken == null ? "" : accessToken)) {
            throw new AppException(ErrorCode.TEST_ATTEMPT_NOT_FOUND, "Không tìm thấy bài làm.");
        }
        return attempt;
    }

    private TestAttempt reportAttempt(String token) {
        if (token == null || token.isEmpty()) throw new AppException(ErrorCode.REPORT_NOT_FOUND, "Không tìm thấy báo cáo");
        return attempts.findFirstByReportTokenAndDeletedAtIsNullOrderByInsertSeqAsc(token)
                .orElseThrow(() -> new AppException(ErrorCode.REPORT_NOT_FOUND, "Không tìm thấy báo cáo"));
    }

    private static void refuseAfterSubmit(TestAttempt attempt) {
        if ("SUBMITTED".equals(attempt.getStatus())) throw new AppException(ErrorCode.ATTEMPT_ALREADY_SUBMITTED, "Bài đã nộp nên không sửa được nữa.");
    }

    private static void requireTestType(TestAttempt attempt) {
        if (attempt.getTestType() == null || attempt.getTestType().isEmpty()) throw new AppException(ErrorCode.INVALID_STATUS_TRANSITION, "Chưa chọn bài test.");
    }

    private static boolean isKey(Map<String, String> labels, JsonNode value) {
        return value != null && value.isString() && labels.containsKey(value.stringValue());
    }

    private String newAttemptCode() {
        Set<String> taken = new HashSet<>(attempts.findAllAttemptCodes());
        for (;;) {
            String code = AttemptTokens.newAttemptCode();
            if (!taken.contains(code)) return code;
        }
    }

    /** BR-34: questions 1–3 are required when the form is sent. */
    private ObjectNode buildNeeds(JsonNode given) {
        JsonNode value = JsCoercion.isNullish(given) ? JsCoercion.emptyObject() : given;
        List<ErrorDetail> errors = new ArrayList<>();
        JsonNode purpose = JsCoercion.prop(value, "studyPurpose");
        String studyPurpose = isKey(Enums.STUDY_PURPOSE, purpose) ? purpose.stringValue() : null;
        if (studyPurpose == null) errors.add(ErrorDetail.of("learningNeeds.studyPurpose", "REQUIRED", "Vui lòng chọn mục đích học"));
        Double targetScore = JsCoercion.intOrNull(JsCoercion.prop(value, "targetScore"), 10, 90);
        if (!JsCoercion.isInteger(targetScore)) {
            errors.add(ErrorDetail.of("learningNeeds.targetScore", targetScore == null ? "REQUIRED" : "OUT_OF_RANGE", "Target là số từ 10 đến 90"));
        }
        JsonNode timeframe = JsCoercion.prop(value, "examTimeframe");
        String examTimeframe = isKey(Enums.TIMEFRAME, timeframe) ? timeframe.stringValue() : null;
        if (examTimeframe == null) errors.add(ErrorDetail.of("learningNeeds.examTimeframe", "REQUIRED", "Vui lòng chọn thời gian dự kiến thi"));
        if (!errors.isEmpty()) throw AppException.validation(errors);
        ObjectNode needs = views.mapper().createObjectNode();
        needs.put("studyPurpose", studyPurpose);
        needs.put("targetScore", targetScore.longValue());
        needs.put("examTimeframe", examTimeframe);
        needs.put("studySchedule", JsCoercion.slice(JsCoercion.text(JsCoercion.prop(value, "studySchedule")), 200));
        needs.put("priorExperience", JsCoercion.slice(JsCoercion.text(JsCoercion.prop(value, "priorExperience")), 500));
        needs.put("wantsConsultation", JsCoercion.truthy(JsCoercion.prop(value, "wantsConsultation")));
        needs.put("submittedAt", Times.iso(views.now()));
        return needs;
    }

    private static GuestAttemptView guestView(TestAttempt attempt) {
        return new GuestAttemptView(attempt.getId(), attempt.getAttemptCode(), attempt.getStatus(), attempt.getTestType(), attempt.getTargetGroup(),
                attempt.getResultChannel(), attempt.getResultEmail(), attempt.getLearningNeeds(), Times.iso(attempt.getSubmittedAt()));
    }
}
