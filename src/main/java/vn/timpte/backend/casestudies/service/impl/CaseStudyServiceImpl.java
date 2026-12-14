package vn.timpte.backend.casestudies.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.node.StringNode;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.casestudies.dto.CaseStudyDeletedResponse;
import vn.timpte.backend.casestudies.dto.CaseStudyResponse;
import vn.timpte.backend.casestudies.dto.PublicCaseStudyCourse;
import vn.timpte.backend.casestudies.dto.PublicCaseStudyResponse;
import vn.timpte.backend.casestudies.dto.SectionCompleteness;
import vn.timpte.backend.casestudies.entity.CaseStudy;
import vn.timpte.backend.casestudies.repository.CaseStudyRepository;
import vn.timpte.backend.casestudies.service.CaseStudyService;
import vn.timpte.backend.common.enums.Enums;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.exception.ErrorDetail;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.common.response.PageResult;
import vn.timpte.backend.common.util.LooseJson;
import vn.timpte.backend.common.util.Slugs;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.common.web.ListQuery;
import vn.timpte.backend.courses.dto.CourseSummary;
import vn.timpte.backend.courses.service.CourseLookupService;

@Service
public class CaseStudyServiceImpl implements CaseStudyService {

    /** Entity type of audit entries. */
    static final String NAME = "caseStudies";
    private static final List<String> SKILLS = List.of("listening", "reading", "speaking", "writing");
    private static final Pattern SCORE_SEPARATORS = Pattern.compile("[" + LooseJson.JS_SPACE + ",;]+");
    private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

    private final CaseStudyRepository repository;
    private final CourseLookupService courses;
    private final AuditService audit;
    private final Clock clock;

    public CaseStudyServiceImpl(CaseStudyRepository repository, CourseLookupService courses, AuditService audit, Clock clock) {
        this.repository = repository;
        this.courses = courses;
        this.audit = audit;
        this.clock = clock;
    }

    /* ---------------------------------------------------------------- admin */

    @Override
    @Transactional(readOnly = true)
    public PageResult<CaseStudyResponse> list(Map<String, String> params) {
        ListQuery query = ListQuery.from(params, "createdAt:desc");
        Filtered filtered = filtered(params);
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("ALL", filtered.all().size());
        Enums.CASE_STUDY_DISPLAY_STATUS.keySet().forEach(status -> counts.put(status, 0));
        filtered.all().forEach(item -> counts.merge(displayStatus(item), 1, Integer::sum));
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("statusCounts", counts);
        List<CaseStudy> sorted = query.sort(filtered.items(), item -> sortValue(item, query.sortField()));
        Map<String, CourseSummary> courseMap = liveCourses();
        return PageResult.of(sorted, query.page(), query.pageSize(), meta).map(item -> toAdmin(item, courseMap.get(item.getCourseId())));
    }

    @Override
    @Transactional(readOnly = true)
    public CaseStudyResponse get(String id) {
        return toAdmin(findOr404(id));
    }

    @Override
    @Transactional
    public CaseStudyResponse create(JsonNode body, String actorId) {
        CaseStudy item = new CaseStudy();
        build(LooseJson.object(body), null, item);
        item.setStatus("DRAFT");
        EntityAudit.created(item, actorId, now());
        item.setSeq(repository.maxSeq() + 1);
        repository.save(item);
        audit.record(actorId, "CREATE", NAME, item.getId(), null, snapshot(item));
        return toAdmin(item);
    }

    @Override
    @Transactional
    public CaseStudyResponse update(String id, JsonNode body, String actorId) {
        ObjectNode fields = LooseJson.object(body);
        CaseStudy item = findOr404(id);
        CaseStudyResponse before = snapshot(item);
        String status = statusOf(fields, item);
        build(fields, item, item);
        item.setStatus(status);
        EntityAudit.touched(item, actorId, now());
        repository.save(item);
        audit.record(actorId, "UPDATE", NAME, item.getId(), before, snapshot(item));
        return toAdmin(item);
    }

    @Override
    @Transactional
    public CaseStudyResponse publish(String id, String actorId) {
        CaseStudy item = findOr404(id);
        assertEligible(item);
        CaseStudyResponse before = snapshot(item);
        Instant at = now();
        item.setStatus("PUBLISHED");
        if (item.getPublishedAt() == null) item.setPublishedAt(at);
        EntityAudit.touched(item, actorId, at);
        repository.save(item);
        audit.record(actorId, "PUBLISH", NAME, item.getId(), before, snapshot(item));
        return toAdmin(item);
    }

    @Override
    @Transactional
    public CaseStudyDeletedResponse delete(String id, String actorId) {
        CaseStudy item = findOr404(id);
        CaseStudyResponse before = snapshot(item);
        EntityAudit.softDeleted(item, actorId, now());
        repository.save(item);
        audit.record(actorId, "DELETE", NAME, item.getId(), before, snapshot(item));
        return new CaseStudyDeletedResponse(item.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<List<?>> exportRows(JsonNode body) {
        ObjectNode fields = LooseJson.object(body);
        JsonNode ids = fields.get("ids");
        List<CaseStudy> items;
        if (ids != null && ids.isArray() && !ids.isEmpty()) {
            items = LooseJson.strings(ids).stream().map(this::findLive).filter(Objects::nonNull).toList();
        } else {
            ListQuery newestFirst = new ListQuery(1, 10, "createdAt", true, "");
            items = newestFirst.sort(filtered(LooseJson.truthyParams(fields.get("filter"))).items(), CaseStudy::getCreatedAt);
        }
        Map<String, CourseSummary> courseMap = liveCourses();
        List<List<?>> rows = new ArrayList<>();
        for (CaseStudy item : items) {
            CourseSummary course = item.getCourseId() == null ? null : courseMap.get(item.getCourseId());
            rows.add(List.of(item.getStudentName(), item.getHeadline(), course == null ? "" : course.name(),
                    scoreText(item.getStartScore()) + " → " + scoreText(item.getResultScore()),
                    Enums.labelOf(Enums.CASE_STUDY_DISPLAY_STATUS, displayStatus(item))));
        }
        return rows;
    }

    /* --------------------------------------------------------------- public */

    @Override
    @Transactional(readOnly = true)
    public PageResult<PublicCaseStudyResponse> publicList(Map<String, String> params) {
        ListQuery query = ListQuery.from(params, "publishedAt:desc");
        String purpose = params.get("studyPurpose");
        String featured = params.get("isFeatured");
        String excludeId = params.get("excludeId");
        String courseId = params.get("courseId");
        List<CaseStudy> items = published().stream()
                .filter(item -> isBlank(purpose) || purpose.equals(item.getStudyPurpose()))
                .filter(item -> !"true".equals(featured) || item.getIsFeatured())
                .filter(item -> isBlank(excludeId) || !excludeId.equals(item.getId()))
                .filter(item -> isBlank(courseId) || courseId.equals(item.getCourseId()))
                .toList();
        List<CaseStudy> sorted = query.sort(items, item -> sortValue(item, query.sortField()));
        Map<String, CourseSummary> courseMap = liveCourses();
        return PageResult.of(sorted, query.page(), query.pageSize()).map(item -> toPublic(item, courseMap.get(item.getCourseId())));
    }

    @Override
    @Transactional(readOnly = true)
    public PublicCaseStudyResponse publicGet(String key) {
        return published().stream()
                .filter(item -> key.equals(item.getSlug()) || key.equals(item.getId()))
                .findFirst()
                .map(item -> toPublic(item, courseOf(item)))
                .orElseThrow(() -> new AppException(ErrorCode.CASE_STUDY_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public long countLiveByCourseId(String courseId) {
        return courseId == null ? 0 : repository.countByCourseIdAndDeletedAtIsNull(courseId);
    }

    /* -------------------------------------------------------------- helpers */

    private record Filtered(List<CaseStudy> items, List<CaseStudy> all) {
    }

    /** {@code keyword} in the student's name and headline, {@code displayStatus} when it is a known one. */
    private Filtered filtered(Map<String, String> params) {
        String keyword = Slugs.searchable(params.getOrDefault("keyword", ""));
        List<CaseStudy> all = live().stream()
                .filter(item -> keyword.isEmpty() || Slugs.searchable(item.getStudentName() + " " + item.getHeadline()).contains(keyword))
                .toList();
        String status = params.get("displayStatus");
        List<CaseStudy> items = !isBlank(status) && Enums.CASE_STUDY_DISPLAY_STATUS.containsKey(status)
                ? all.stream().filter(item -> displayStatus(item).equals(status)).toList()
                : all;
        return new Filtered(items, all);
    }

    /** BR-83 */
    static String displayStatus(CaseStudy item) {
        if (!"PUBLISHED".equals(item.getStatus())) return "DRAFT";
        return item.getIsVerified() && item.getHasConsent() ? "PUBLISHED" : "AWAITING_CONDITIONS";
    }

    /** BR-82: warnings only. */
    private static SectionCompleteness completeness(CaseStudy item) {
        boolean section01 = has(item.getStudentName()) && has(item.getHeadline()) && item.getStartScore() != null && item.getTargetScore() != null
                && item.getResultScore() != null && has(item.getStudyDurationText());
        boolean section02 = has(item.getContext()) && size(item.getStruggles()) > 0;
        JsonNode problem = LooseJson.get(item.getAssessment(), "problem");
        boolean section03 = !LooseJson.isNil(problem) && !(problem.isString() && problem.asString().isEmpty());
        boolean section04 = size(item.getSolutions()) > 0;
        boolean section05 = size(item.getMilestones()) > 0;
        boolean section06 = has(item.getResultSummary()) && SKILLS.stream().allMatch(skill -> {
            JsonNode score = LooseJson.get(item.getSubScores(), skill);
            return score != null && !score.isNull() && LooseJson.number(score) > 0;
        });
        boolean section07 = size(item.getTestimonials()) > 0;
        return new SectionCompleteness(section01, section02, section03, section04, section05, section06, section07);
    }

    private CaseStudyResponse toAdmin(CaseStudy item) {
        return toAdmin(item, courseOf(item));
    }

    private static CaseStudyResponse toAdmin(CaseStudy item, CourseSummary course) {
        SectionCompleteness sections = completeness(item);
        return view(item, displayStatus(item), sections, sections.count(), course == null ? null : course.name(),
                scoreDiff(item.getTargetScore(), item.getStartScore()), scoreDiff(item.getResultScore(), item.getStartScore()));
    }

    /** The stored record alone (audit entries). */
    private static CaseStudyResponse snapshot(CaseStudy item) {
        return view(item, null, null, null, null, null, null);
    }

    private static CaseStudyResponse view(CaseStudy c, String displayStatus, SectionCompleteness sections, Integer completed, String courseName,
                                          Integer scoreGap, Integer scoreGain) {
        return new CaseStudyResponse(c.getId(), c.getSlug(), c.getStatus(), c.getIsVerified(), c.getHasConsent(), c.getIsFeatured(),
                Times.iso(c.getPublishedAt()), c.getStudentName(), c.getFeaturedStudentId(), c.getStudentProfile(), c.getSegmentTag(),
                c.getStudyPurpose(), c.getHeadline(), c.getIntro(), c.getCourseId(), c.getStartScore(), c.getTargetScore(), c.getResultScore(),
                c.getStudyDurationText(), c.getPhotoUrl(), c.getTeacherName(), c.getContext(), c.getFirstConsultQuote(), c.getStruggles(),
                c.getAssessment(), c.getSolutions(), c.getMockScores(), c.getMilestones(), c.getSubScores(), c.getResultSummary(),
                c.getScoreReportImageUrl(), c.getTestimonials(), Times.iso(c.getCreatedAt()), c.getCreatedBy(), Times.iso(c.getUpdatedAt()),
                c.getUpdatedBy(), Times.iso(c.getDeletedAt()), displayStatus, sections, completed, courseName, scoreGap, scoreGain);
    }

    private static PublicCaseStudyResponse toPublic(CaseStudy c, CourseSummary course) {
        // A hidden course keeps its name on the story but has no page to link to.
        PublicCaseStudyCourse courseView = course == null ? null
                : new PublicCaseStudyCourse(course.id(), course.isHidden() ? null : course.slug(), course.name(), course.programLine());
        return new PublicCaseStudyResponse(c.getId(), c.getSlug(), c.getIsFeatured(), Times.iso(c.getPublishedAt()), c.getStudentName(),
                c.getStudentProfile(), c.getSegmentTag(), c.getStudyPurpose(), c.getHeadline(), c.getIntro(), c.getCourseId(), c.getStartScore(),
                c.getTargetScore(), c.getResultScore(), c.getStudyDurationText(), c.getPhotoUrl(), c.getContext(), c.getFirstConsultQuote(),
                c.getStruggles(), c.getAssessment(), c.getSolutions(), c.getMockScores(), c.getMilestones(), c.getSubScores(), c.getResultSummary(),
                c.getScoreReportImageUrl(), c.getTestimonials(), Times.iso(c.getCreatedAt()), Times.iso(c.getUpdatedAt()), courseView,
                scoreDiff(c.getResultScore(), c.getStartScore()));
    }

    /** BR-80 and the field rules: validates {@code body} and writes the editable fields of {@code target} (not {@code status}). */
    private void build(ObjectNode body, CaseStudy current, CaseStudy target) {
        String studentName = LooseJson.text(body.get("studentName"), 100);
        String headline = LooseJson.text(body.get("headline"), 200);
        if (studentName.isEmpty() || headline.isEmpty()) {
            List<ErrorDetail> details = new ArrayList<>();
            if (studentName.isEmpty()) details.add(ErrorDetail.of("studentName", "REQUIRED", "Cần nhập họ tên và tiêu đề"));
            if (headline.isEmpty()) details.add(ErrorDetail.of("headline", "REQUIRED", "Cần nhập họ tên và tiêu đề"));
            throw AppException.validation(details);
        }
        List<ErrorDetail> errors = new ArrayList<>();
        Integer startScore = score(body.get("startScore"), "startScore", errors);
        Integer targetScore = score(body.get("targetScore"), "targetScore", errors);
        Integer resultScore = score(body.get("resultScore"), "resultScore", errors);
        String courseId = LooseJson.textOrNull(body.get("courseId"));
        if (courseId != null && !courses.existsLive(courseId)) errors.add(ErrorDetail.of("courseId", "INVALID", "Khóa học không tồn tại"));

        ObjectNode subScores = JSON.objectNode();
        for (String skill : SKILLS) {
            Double number = LooseJson.intOrNull(LooseJson.get(body.get("subScores"), skill), 10, 90);
            boolean invalid = number != null && number.isNaN();
            if (invalid) errors.add(ErrorDetail.of("subScores." + skill, "OUT_OF_RANGE", "Điểm kỹ năng phải là số nguyên từ 10 đến 90"));
            if (number == null || invalid) subScores.putNull(skill); else subScores.put(skill, number.intValue());
        }
        ArrayNode mockScores = JSON.arrayNode();
        JsonNode rawMock = body.get("mockScores");
        List<JsonNode> mockValues = new ArrayList<>();
        if (rawMock != null && rawMock.isArray()) rawMock.forEach(mockValues::add);
        else for (String token : SCORE_SEPARATORS.split(LooseJson.string(rawMock), -1)) mockValues.add(StringNode.valueOf(token));
        for (JsonNode value : mockValues) {
            Double number = LooseJson.intOrNull(value, 0, 90);
            if (LooseJson.isInteger(number) && mockScores.size() < 52) mockScores.add(number.intValue());
        }
        ArrayNode milestones = JSON.arrayNode();
        for (JsonNode entry : arrayOf(body.get("milestones"))) {
            ObjectNode milestone = JSON.objectNode();
            milestone.put("periodLabel", LooseJson.slice(LooseJson.text(entry, "periodLabel"), 40));
            Double score = LooseJson.intOrNull(LooseJson.get(entry, "score"), 10, 90);
            if (LooseJson.isInteger(score)) milestone.put("score", score.intValue()); else milestone.putNull("score");
            milestone.put("title", LooseJson.slice(LooseJson.text(entry, "title"), 150));
            milestone.put("description", LooseJson.slice(LooseJson.text(entry, "description"), 600));
            milestone.put("isTurningPoint", LooseJson.truthy(LooseJson.get(entry, "isTurningPoint")));
            if (!milestone.get("title").asString().isEmpty()) milestones.add(milestone);
        }
        ArrayNode solutions = JSON.arrayNode();
        for (JsonNode entry : arrayOf(body.get("solutions"))) {
            ObjectNode solution = JSON.objectNode();
            JsonNode group = LooseJson.get(entry, "group");
            solution.put("group", group != null && group.isString() && Enums.SOLUTION_GROUP.containsKey(group.asString()) ? group.asString() : "PRIORITY_SKILL");
            solution.put("title", LooseJson.slice(LooseJson.text(entry, "title"), 150));
            solution.put("rationale", LooseJson.slice(LooseJson.text(entry, "rationale"), 600));
            solution.put("implementation", LooseJson.slice(LooseJson.text(entry, "implementation"), 600));
            if (!solution.get("title").asString().isEmpty()) solutions.add(solution);
        }
        ArrayNode testimonials = JSON.arrayNode();
        for (JsonNode entry : arrayOf(body.get("testimonials"))) {
            ObjectNode testimonial = JSON.objectNode();
            testimonial.put("quote", LooseJson.slice(LooseJson.text(entry, "quote"), 600));
            testimonial.put("authorName", LooseJson.slice(LooseJson.text(entry, "authorName"), 100));
            testimonial.put("authorRole", LooseJson.slice(LooseJson.text(entry, "authorRole"), 100));
            if (!testimonial.get("quote").asString().isEmpty()) testimonials.add(testimonial);
        }
        if (!errors.isEmpty()) throw AppException.validation(errors);

        JsonNode rawAssessment = body.get("assessment");
        ObjectNode assessment = JSON.objectNode();
        assessment.put("initialReview", LooseJson.text(rawAssessment, "initialReview"));
        assessment.put("problem", LooseJson.slice(LooseJson.text(rawAssessment, "problem"), 200));
        assessment.put("problemDetail", LooseJson.text(rawAssessment, "problemDetail"));
        assessment.set("improvementAreas", titled(LooseJson.get(rawAssessment, "improvementAreas")));
        assessment.set("strengths", titled(LooseJson.get(rawAssessment, "strengths")));
        JsonNode purpose = body.get("studyPurpose");

        target.setSlug(current != null && current.getSlug() != null ? current.getSlug() : uniqueSlug(studentName));
        target.setStatus(current != null && current.getStatus() != null ? current.getStatus() : "DRAFT");
        target.setIsVerified(LooseJson.truthy(body.get("isVerified")));
        target.setHasConsent(LooseJson.truthy(body.get("hasConsent")));
        target.setIsFeatured(LooseJson.truthy(body.get("isFeatured")));
        target.setPublishedAt(current == null ? null : current.getPublishedAt());
        target.setStudentName(studentName);
        target.setFeaturedStudentId(LooseJson.textOrNull(body.get("featuredStudentId")));
        target.setStudentProfile(LooseJson.text(body.get("studentProfile"), 150));
        target.setSegmentTag(LooseJson.text(body.get("segmentTag"), 100));
        target.setStudyPurpose(purpose != null && purpose.isString() && Enums.STUDY_PURPOSE.containsKey(purpose.asString()) ? purpose.asString() : null);
        target.setHeadline(headline);
        target.setIntro(LooseJson.text(body.get("intro")));
        target.setStartScore(startScore);
        target.setTargetScore(targetScore);
        target.setResultScore(resultScore);
        target.setStudyDurationText(LooseJson.text(body.get("studyDurationText"), 50));
        target.setCourseId(courseId);
        target.setTeacherName(LooseJson.text(body.get("teacherName"), 100));
        target.setPhotoUrl(LooseJson.textOrNull(body.get("photoUrl")));
        target.setContext(LooseJson.text(body.get("context")));
        target.setFirstConsultQuote(LooseJson.text(body.get("firstConsultQuote")));
        target.setStruggles(titled(body.get("struggles")));
        target.setAssessment(assessment);
        target.setSolutions(solutions);
        target.setMockScores(mockScores);
        target.setMilestones(milestones);
        target.setSubScores(subScores);
        target.setResultSummary(LooseJson.text(body.get("resultSummary")));
        target.setScoreReportImageUrl(LooseJson.textOrNull(body.get("scoreReportImageUrl")));
        target.setTestimonials(testimonials);
    }

    /** A score 10 → 90 (OUT_OF_RANGE otherwise); null when empty. */
    private static Integer score(JsonNode value, String field, List<ErrorDetail> errors) {
        Double number = LooseJson.intOrNull(value, 10, 90);
        if (number != null && number.isNaN()) {
            errors.add(ErrorDetail.of(field, "OUT_OF_RANGE", "Điểm phải là số nguyên từ 10 đến 90"));
            return null;
        }
        return number == null ? null : number.intValue();
    }

    /** At most 10 {title, description} entries with a title. */
    private static ArrayNode titled(JsonNode list) {
        ArrayNode out = JSON.arrayNode();
        for (JsonNode entry : arrayOf(list)) {
            String title = LooseJson.slice(LooseJson.text(entry, "title"), 150);
            if (title.isEmpty()) continue;
            if (out.size() >= 10) break;
            ObjectNode item = out.addObject();
            item.put("title", title);
            item.put("description", LooseJson.slice(LooseJson.text(entry, "description"), 600));
        }
        return out;
    }

    /** {@code status} of a save: DRAFT ("Lưu nháp") or anything else (keep the current status, 7.6). */
    private static String statusOf(ObjectNode body, CaseStudy current) {
        JsonNode status = body.get("status");
        if (status != null && status.isString() && "DRAFT".equals(status.asString())) return "DRAFT";
        return current.getStatus() != null ? current.getStatus() : "DRAFT";
    }

    /** BR-81 */
    private static void assertEligible(CaseStudy item) {
        List<ErrorDetail> details = new ArrayList<>();
        if (!item.getIsVerified()) details.add(ErrorDetail.of("isVerified", "MUST_BE_TRUE"));
        if (!item.getHasConsent()) details.add(ErrorDetail.of("hasConsent", "MUST_BE_TRUE"));
        if (!details.isEmpty()) throw new AppException(ErrorCode.CASE_STUDY_NOT_ELIGIBLE, ErrorCode.CASE_STUDY_NOT_ELIGIBLE.message(), details);
    }

    private String uniqueSlug(String studentName) {
        return Slugs.unique(studentName, new HashSet<>(repository.findLiveSlugs()));
    }

    private CourseSummary courseOf(CaseStudy item) {
        return item.getCourseId() == null ? null : courses.findLive(item.getCourseId()).orElse(null);
    }

    private Map<String, CourseSummary> liveCourses() {
        Map<String, CourseSummary> map = new LinkedHashMap<>();
        courses.findAllLive().forEach(course -> map.put(course.id(), course));
        return map;
    }

    private List<CaseStudy> live() {
        return repository.findByDeletedAtIsNullOrderBySeqAsc();
    }

    private List<CaseStudy> published() {
        return live().stream().filter(item -> "PUBLISHED".equals(displayStatus(item))).toList();
    }

    private CaseStudy findLive(String id) {
        return id == null ? null : repository.findByIdAndDeletedAtIsNull(id).orElse(null);
    }

    private CaseStudy findOr404(String id) {
        return repository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new AppException(ErrorCode.CASE_STUDY_NOT_FOUND));
    }

    /** The value of a stored field as the original API sorted it ({@code item[field]}). */
    private static Object sortValue(CaseStudy c, String field) {
        return switch (field) {
            case "id" -> c.getId();
            case "slug" -> c.getSlug();
            case "status" -> c.getStatus();
            case "isVerified" -> c.getIsVerified();
            case "hasConsent" -> c.getHasConsent();
            case "isFeatured" -> c.getIsFeatured();
            case "publishedAt" -> c.getPublishedAt();
            case "studentName" -> c.getStudentName();
            case "featuredStudentId" -> c.getFeaturedStudentId();
            case "studentProfile" -> c.getStudentProfile();
            case "segmentTag" -> c.getSegmentTag();
            case "studyPurpose" -> c.getStudyPurpose();
            case "headline" -> c.getHeadline();
            case "intro" -> c.getIntro();
            case "courseId" -> c.getCourseId();
            case "startScore" -> c.getStartScore();
            case "targetScore" -> c.getTargetScore();
            case "resultScore" -> c.getResultScore();
            case "studyDurationText" -> c.getStudyDurationText();
            case "photoUrl" -> c.getPhotoUrl();
            case "teacherName" -> c.getTeacherName();
            case "context" -> c.getContext();
            case "firstConsultQuote" -> c.getFirstConsultQuote();
            case "struggles" -> LooseJson.string(c.getStruggles());
            case "assessment" -> LooseJson.string(c.getAssessment());
            case "solutions" -> LooseJson.string(c.getSolutions());
            case "mockScores" -> LooseJson.string(c.getMockScores());
            case "milestones" -> LooseJson.string(c.getMilestones());
            case "subScores" -> LooseJson.string(c.getSubScores());
            case "resultSummary" -> c.getResultSummary();
            case "scoreReportImageUrl" -> c.getScoreReportImageUrl();
            case "testimonials" -> LooseJson.string(c.getTestimonials());
            case "createdAt" -> c.getCreatedAt();
            case "createdBy" -> c.getCreatedBy();
            case "updatedAt" -> c.getUpdatedAt();
            case "updatedBy" -> c.getUpdatedBy();
            default -> null;
        };
    }

    private static Integer scoreDiff(Integer a, Integer b) {
        return a != null && b != null ? a - b : null;
    }

    private static String scoreText(Integer score) {
        return score == null ? "?" : String.valueOf(score);
    }

    private static boolean has(String value) {
        return value != null && !value.isEmpty();
    }

    private static int size(JsonNode list) {
        return list != null && list.isArray() ? list.size() : 0;
    }

    private static Iterable<JsonNode> arrayOf(JsonNode value) {
        return value != null && value.isArray() ? value : List.of();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isEmpty();
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }
}
