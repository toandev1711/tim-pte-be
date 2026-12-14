package vn.timpte.backend.courses.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.casestudies.service.CaseStudyService;
import vn.timpte.backend.common.enums.Enums;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.exception.ErrorDetail;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.common.response.PageResult;
import vn.timpte.backend.common.util.LooseJson;
import vn.timpte.backend.common.util.Slugs;
import vn.timpte.backend.common.web.ListQuery;
import vn.timpte.backend.content.service.ContentService;
import vn.timpte.backend.courses.dto.BulkVisibilityResponse;
import vn.timpte.backend.courses.dto.CourseDeletedResponse;
import vn.timpte.backend.courses.dto.CourseResponse;
import vn.timpte.backend.courses.dto.CourseUsageResponse;
import vn.timpte.backend.courses.dto.PublicCourseListResponse;
import vn.timpte.backend.courses.dto.PublicCourseResponse;
import vn.timpte.backend.courses.entity.Course;
import vn.timpte.backend.courses.repository.CourseRepository;
import vn.timpte.backend.courses.service.CourseService;
import vn.timpte.backend.undo.dto.UndoSnapshot;
import vn.timpte.backend.undo.dto.UndoTicket;
import vn.timpte.backend.undo.service.UndoService;

@Service
public class CourseServiceImpl implements CourseService {

    /** Entity type of audit entries and undo snapshots. */
    static final String NAME = "courses";
    /** Site content collection of the featured students (none in the seed data). */
    static final String FEATURED_STUDENTS = "featuredStudents";
    private static final List<String> PROFICIENCIES = List.copyOf(Enums.COURSE_PROFICIENCY.keySet());
    private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

    private final CourseRepository repository;
    private final CaseStudyService caseStudies;
    private final ContentService content;
    private final AuditService audit;
    private final UndoService undo;
    private final Clock clock;

    public CourseServiceImpl(CourseRepository repository, CaseStudyService caseStudies, ContentService content, AuditService audit,
                             UndoService undo, Clock clock) {
        this.repository = repository;
        this.caseStudies = caseStudies;
        this.content = content;
        this.audit = audit;
        this.undo = undo;
        this.clock = clock;
    }

    /* ---------------------------------------------------------------- admin */

    @Override
    @Transactional(readOnly = true)
    public PageResult<CourseResponse> list(Map<String, String> params) {
        ListQuery query = ListQuery.from(params, "sortOrder:asc");
        Filtered filtered = filtered(params);
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("groupCounts", countBy(filtered.all(), Course::getCourseGroup, Enums.COURSE_GROUP.keySet()));
        List<Course> sorted = query.sort(filtered.items(), course -> sortValue(course, query.sortField()));
        Usages usages = usages();
        return PageResult.of(sorted, query.page(), query.pageSize(), meta).map(course -> CourseViews.admin(course, usages.of(course.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public CourseResponse get(String id) {
        return toAdmin(findOr404(id));
    }

    @Override
    @Transactional
    public CourseResponse create(JsonNode body, String actorId) {
        Course course = new Course();
        build(LooseJson.object(body), null, course);
        EntityAudit.created(course, actorId, now());
        course.setSeq(repository.maxSeq() + 1);
        repository.save(course);
        audit.record(actorId, "CREATE", NAME, course.getId(), null, CourseViews.admin(course, null));
        return toAdmin(course);
    }

    @Override
    @Transactional
    public CourseResponse update(String id, JsonNode body, String actorId) {
        ObjectNode fields = LooseJson.object(body);
        Course course = findOr404(id);
        CourseResponse before = CourseViews.admin(course, null);
        build(fields, course, course);
        EntityAudit.touched(course, actorId, now());
        repository.save(course);
        audit.record(actorId, "UPDATE", NAME, course.getId(), before, CourseViews.admin(course, null));
        return toAdmin(course);
    }

    @Override
    @Transactional
    public CourseResponse setVisibility(String id, JsonNode body, String actorId) {
        ObjectNode fields = LooseJson.object(body);
        Course course = findOr404(id);
        setVisibility(List.of(course), LooseJson.truthy(fields.get("isHidden")), "VISIBILITY", actorId);
        return toAdmin(course);
    }

    @Override
    @Transactional
    public BulkVisibilityResponse bulkVisibility(JsonNode body, String actorId) {
        ObjectNode fields = LooseJson.object(body);
        List<String> ids = LooseJson.ids(fields);
        List<Course> courses = ids.stream().map(this::findLive).filter(Objects::nonNull).toList();
        List<UndoSnapshot> snapshots = new ArrayList<>();
        for (Course course : courses) {
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("isHidden", course.getIsHidden());
            snapshots.add(new UndoSnapshot(course.getId(), values));
        }
        UndoTicket ticket = undo.remember(NAME, snapshots);
        setVisibility(courses, LooseJson.truthy(fields.get("isHidden")), "BULK_VISIBILITY", actorId);
        Set<String> affected = new LinkedHashSet<>(courses.stream().map(Course::getId).toList());
        List<String> skipped = ids.stream().filter(id -> !affected.contains(id)).toList();
        return new BulkVisibilityResponse(List.copyOf(affected), skipped, ticket.undoToken(), ticket.undoExpiresAt());
    }

    @Override
    @Transactional
    public CourseDeletedResponse delete(String id, String actorId) {
        Course course = findOr404(id);
        CourseUsageResponse usage = usage(course.getId());
        if (usage.caseStudies() > 0 || usage.featuredStudents() > 0) {
            List<String> parts = new ArrayList<>();
            if (usage.featuredStudents() > 0) parts.add(usage.featuredStudents() + " học viên tiêu biểu");
            if (usage.caseStudies() > 0) parts.add(usage.caseStudies() + " câu chuyện học viên");
            throw new AppException(ErrorCode.COURSE_IN_USE,
                    "Khóa học đang được dùng bởi " + String.join(" và ", parts) + ". Hãy gỡ liên kết trước khi xóa.");
        }
        CourseResponse before = CourseViews.admin(course, null);
        EntityAudit.softDeleted(course, actorId, now());
        repository.save(course);
        audit.record(actorId, "DELETE", NAME, course.getId(), before, CourseViews.admin(course, null));
        return new CourseDeletedResponse(course.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<List<?>> exportRows(JsonNode body) {
        ObjectNode fields = LooseJson.object(body);
        JsonNode ids = fields.get("ids");
        List<Course> courses;
        if (ids != null && ids.isArray() && !ids.isEmpty()) {
            courses = LooseJson.strings(ids).stream().map(this::findLive).filter(Objects::nonNull).toList();
        } else {
            ListQuery bySortOrder = new ListQuery(1, 10, "sortOrder", false, "");
            courses = bySortOrder.sort(filtered(LooseJson.truthyParams(fields.get("filter"))).items(), Course::getSortOrder);
        }
        List<List<?>> rows = new ArrayList<>();
        for (Course course : courses) {
            rows.add(List.of(course.getName(), Enums.labelOf(Enums.COURSE_GROUP, course.getCourseGroup()), nn(course.getEntryScoreText()),
                    nn(course.getExitScoreText()), nn(course.getDurationText())));
        }
        return rows;
    }

    /* --------------------------------------------------------------- public */

    @Override
    @Transactional(readOnly = true)
    public PublicCourseListResponse publicList(Map<String, String> params) {
        String line = params.get("programLine");
        String group = params.get("courseGroup");
        List<PublicCourseResponse> items = visible().stream()
                .filter(course -> isBlank(line) || line.equals(course.getProgramLine()))
                .filter(course -> isBlank(group) || group.equals(course.getCourseGroup()))
                .map(CourseViews::publicView)
                .toList();
        return new PublicCourseListResponse(items);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicCourseResponse publicGet(String key) {
        return visible().stream()
                .filter(course -> key.equals(course.getSlug()) || key.equals(course.getId()))
                .findFirst()
                .map(CourseViews::publicView)
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
    }

    /* -------------------------------------------------------------- helpers */

    private record Filtered(List<Course> items, List<Course> all) {
    }

    /** {@code courseGroup} (default PTE, ALL = every group) and {@code keyword} in the name. */
    private Filtered filtered(Map<String, String> params) {
        String group = params.get("courseGroup");
        if (isBlank(group)) group = "PTE";
        String keyword = Slugs.searchable(params.getOrDefault("keyword", ""));
        List<Course> all = live().stream().filter(course -> keyword.isEmpty() || Slugs.searchable(course.getName()).contains(keyword)).toList();
        String wanted = group;
        List<Course> items = "ALL".equals(group) ? all : all.stream().filter(course -> wanted.equals(course.getCourseGroup())).toList();
        return new Filtered(items, all);
    }

    /** BR-64 (+ BR-61 for the duration fields): validates {@code body} and writes the editable fields of {@code target}. */
    private void build(ObjectNode body, Course current, Course target) {
        List<ErrorDetail> errors = new ArrayList<>();
        String name = LooseJson.text(body.get("name"), 150);
        if (name.isEmpty()) errors.add(ErrorDetail.of("name", "REQUIRED", "Vui lòng nhập tên khóa học"));
        String courseGroup = enumValue(body.get("courseGroup"), Enums.COURSE_GROUP, "PTE");
        String programLine = "PTE".equals(courseGroup) ? enumValue(body.get("programLine"), Enums.PROGRAM_LINE, "PTE_ACADEMIC") : null;
        String durationMode = enumValue(body.get("durationMode"), Enums.DURATION_MODE, "MATRIX");

        ArrayNode tags = JSON.arrayNode();
        JsonNode rawTags = body.get("tags");
        if (rawTags != null && rawTags.isArray()) {
            rawTags.forEach(tag -> addText(tags, LooseJson.text(tag)));
        } else {
            for (String tag : LooseJson.string(rawTags).split(",")) addText(tags, LooseJson.trim(tag));
        }
        String fee = LooseJson.string(body.get("tuitionFee")).replaceAll("[^0-9]", "");
        Long tuitionFee = fee.isEmpty() ? null : toLong(new java.math.BigDecimal(fee).doubleValue());

        // Targets keep their ids so the matrix columns follow them; new ones get one.
        Set<String> usedIds = new HashSet<>();
        List<ObjectNode> targets = new ArrayList<>();
        JsonNode rawTargets = body.get("durationTargets");
        if (rawTargets != null && rawTargets.isArray()) {
            int index = 0;
            for (JsonNode item : rawTargets) {
                String id = Slugs.slugify(LooseJson.text(item, "id"));
                if (id.isEmpty()) id = "t" + (index + 1);
                while (usedIds.contains(id)) id = id + "-" + (index + 1);
                usedIds.add(id);
                ObjectNode targetNode = JSON.objectNode();
                targetNode.put("id", id);
                targetNode.put("label", LooseJson.slice(LooseJson.text(item, "label"), 80));
                if ("OPTIONS".equals(durationMode)) {
                    targetNode.put("goalText", LooseJson.slice(LooseJson.text(item, "goalText"), 60));
                    targetNode.put("weeksText", LooseJson.slice(LooseJson.text(item, "weeksText"), 20));
                    targetNode.put("description", LooseJson.slice(LooseJson.text(item, "description"), 300));
                }
                if (!targetNode.get("label").asString().isEmpty()) targets.add(targetNode);
                index++;
            }
        }
        // BR-61: a removed target also drops its row of the matrix.
        ObjectNode matrix = JSON.objectNode();
        if ("MATRIX".equals(durationMode)) {
            for (ObjectNode targetNode : targets) {
                String id = targetNode.get("id").asString();
                JsonNode row = LooseJson.get(body.get("durationMatrix"), id);
                ObjectNode cells = matrix.putObject(id);
                for (String key : PROFICIENCIES) {
                    String cell = LooseJson.slice(LooseJson.text(row, key), 20);
                    if (cell.isEmpty()) cells.putNull(key); else cells.put(key, cell);
                }
            }
        }

        ArrayNode audiences = JSON.arrayNode();
        for (JsonNode item : arrayOf(body.get("audiences"))) {
            ObjectNode audience = JSON.objectNode();
            audience.put("iconKey", enumValue(LooseJson.get(item, "iconKey"), Enums.AUDIENCE_ICON, "target"));
            audience.put("title", LooseJson.slice(LooseJson.text(item, "title"), 120));
            audience.put("description", LooseJson.slice(LooseJson.text(item, "description"), 400));
            if (!audience.get("title").asString().isEmpty() || !audience.get("description").asString().isEmpty()) audiences.add(audience);
        }
        // [BỔ SUNG] durationTargetId + weeksText: a stage can belong to one option (the levels of the PTE Core page).
        Set<String> targetIds = new HashSet<>();
        targets.forEach(targetNode -> targetIds.add(targetNode.get("id").asString()));
        ArrayNode stages = JSON.arrayNode();
        for (JsonNode item : arrayOf(body.get("stages"))) {
            ObjectNode stage = JSON.objectNode();
            stage.put("title", LooseJson.slice(LooseJson.text(item, "title"), 150));
            stage.put("focusNote", LooseJson.slice(LooseJson.text(item, "focusNote"), 200));
            stage.put("description", LooseJson.slice(LooseJson.text(item, "description"), 1000));
            stage.put("expectedResult", LooseJson.slice(LooseJson.text(item, "expectedResult"), 400));
            JsonNode targetId = LooseJson.get(item, "durationTargetId");
            if ("OPTIONS".equals(durationMode) && targetId != null && targetId.isString() && targetIds.contains(targetId.asString())) {
                stage.put("durationTargetId", targetId.asString());
            } else {
                stage.putNull("durationTargetId");
            }
            stage.put("weeksText", LooseJson.slice(LooseJson.text(item, "weeksText"), 20));
            if (!stage.get("title").asString().isEmpty()) stages.add(stage);
        }
        ArrayNode faqs = JSON.arrayNode();
        int index = 0;
        for (JsonNode item : arrayOf(body.get("faqs"))) {
            String question = LooseJson.text(item, "question");
            String answer = LooseJson.text(item, "answer");
            if (!question.isEmpty()) {
                if (answer.isEmpty()) {
                    errors.add(ErrorDetail.of("faqs[" + index + "].answer", "REQUIRED", "Câu hỏi “" + question + "” chưa có câu trả lời"));
                }
                ObjectNode faq = faqs.addObject();
                faq.put("question", question);
                faq.put("answer", answer);
            }
            index++;
        }
        if (!errors.isEmpty()) throw AppException.validation(errors);

        ArrayNode outcomes = JSON.arrayNode();
        JsonNode rawOutcomes = body.get("outcomes");
        if (rawOutcomes != null && rawOutcomes.isArray()) {
            rawOutcomes.forEach(line -> addText(outcomes, LooseJson.text(line)));
        } else {
            for (String line : LooseJson.string(rawOutcomes).split("\n")) addText(outcomes, LooseJson.trim(line));
        }
        Double sortOrder = LooseJson.intOrNull(body.get("sortOrder"));
        Integer order = LooseJson.isInteger(sortOrder) && Math.abs(sortOrder) <= Integer.MAX_VALUE ? (Integer) sortOrder.intValue()
                : current != null && current.getSortOrder() != null ? current.getSortOrder() : nextSortOrder();

        target.setSlug(current != null ? current.getSlug() : uniqueSlug(name));
        target.setName(name);
        target.setCourseGroup(courseGroup);
        target.setProgramLine(programLine);
        target.setLevelLabel(LooseJson.text(body.get("levelLabel"), 50));
        target.setCertificatePurpose(LooseJson.text(body.get("certificatePurpose"), 150));
        target.setKicker(LooseJson.text(body.get("kicker"), 100));
        target.setTags(tags);
        target.setShortDescription(LooseJson.text(body.get("shortDescription"), 500));
        target.setObjective(LooseJson.text(body.get("objective")));
        target.setEntryScoreText(LooseJson.text(body.get("entryScoreText"), 50));
        target.setExitScoreText(LooseJson.text(body.get("exitScoreText"), 50));
        target.setDurationText(LooseJson.text(body.get("durationText"), 50));
        target.setTuitionFee(tuitionFee);
        target.setCoverImageUrl(LooseJson.textOrNull(body.get("coverImageUrl")));
        target.setDurationMode(durationMode);
        ArrayNode targetArray = JSON.arrayNode();
        if (!"NONE".equals(durationMode)) targets.forEach(targetArray::add);
        target.setDurationTargets(targetArray);
        target.setDurationMatrix(matrix);
        target.setDurationNote(LooseJson.text(body.get("durationNote"), 255));
        target.setAudiences(audiences);
        target.setStages(stages);
        target.setOutcomes(outcomes);
        target.setFaqs(faqs);
        target.setIsHidden(LooseJson.truthy(body.get("isHidden")));
        target.setSortOrder(order);
    }

    private void setVisibility(List<Course> courses, boolean isHidden, String action, String actorId) {
        Instant at = now();
        for (Course course : courses) {
            CourseResponse before = CourseViews.admin(course, null);
            course.setIsHidden(isHidden);
            EntityAudit.touched(course, actorId, at);
            repository.save(course);
            audit.record(actorId, action, NAME, course.getId(), before, CourseViews.admin(course, null));
        }
    }

    private int nextSortOrder() {
        int max = 0;
        for (Course course : live()) max = Math.max(max, course.getSortOrder() == null ? 0 : course.getSortOrder());
        return max + 1;
    }

    /** BR-46: unique among live courses. */
    private String uniqueSlug(String name) {
        return Slugs.unique(name, new HashSet<>(repository.findLiveSlugs()));
    }

    private CourseResponse toAdmin(Course course) {
        return CourseViews.admin(course, usage(course.getId()));
    }

    /** Live records pointing at a course (BR-62). */
    private CourseUsageResponse usage(String courseId) {
        return usages().of(courseId);
    }

    private record Usages(CaseStudyService caseStudies, List<JsonNode> featuredStudents) {
        CourseUsageResponse of(String courseId) {
            long featured = featuredStudents.stream()
                    .filter(item -> !LooseJson.truthy(item.get("deletedAt")))
                    .filter(item -> item.path("courseId").isString() && item.path("courseId").asString().equals(courseId))
                    .count();
            return new CourseUsageResponse(caseStudies.countLiveByCourseId(courseId), featured);
        }
    }

    private Usages usages() {
        return new Usages(caseStudies, content.items(FEATURED_STUDENTS));
    }

    private List<Course> live() {
        return repository.findByDeletedAtIsNullOrderBySeqAsc();
    }

    /** Visible courses by sortOrder (stable: ties keep the original order). */
    private List<Course> visible() {
        List<Course> visible = live().stream().filter(course -> !course.getIsHidden()).toList();
        return new ListQuery(1, 10, "sortOrder", false, "").sort(visible, Course::getSortOrder);
    }

    private Course findLive(String id) {
        return id == null ? null : repository.findByIdAndDeletedAtIsNull(id).orElse(null);
    }

    private Course findOr404(String id) {
        return repository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
    }

    /** The value of a list field as the original API sorted it ({@code item[field]}). */
    private static Object sortValue(Course course, String field) {
        return switch (field) {
            case "id" -> course.getId();
            case "slug" -> course.getSlug();
            case "name" -> course.getName();
            case "courseGroup" -> course.getCourseGroup();
            case "programLine" -> course.getProgramLine();
            case "levelLabel" -> course.getLevelLabel();
            case "certificatePurpose" -> course.getCertificatePurpose();
            case "kicker" -> course.getKicker();
            case "tags" -> LooseJson.string(course.getTags());
            case "shortDescription" -> course.getShortDescription();
            case "objective" -> course.getObjective();
            case "entryScoreText" -> course.getEntryScoreText();
            case "exitScoreText" -> course.getExitScoreText();
            case "durationText" -> course.getDurationText();
            case "tuitionFee" -> course.getTuitionFee();
            case "coverImageUrl" -> course.getCoverImageUrl();
            case "durationMode" -> course.getDurationMode();
            case "durationTargets" -> LooseJson.string(course.getDurationTargets());
            case "durationMatrix" -> LooseJson.string(course.getDurationMatrix());
            case "durationNote" -> course.getDurationNote();
            case "audiences" -> LooseJson.string(course.getAudiences());
            case "stages" -> LooseJson.string(course.getStages());
            case "outcomes" -> LooseJson.string(course.getOutcomes());
            case "faqs" -> LooseJson.string(course.getFaqs());
            case "isHidden" -> course.getIsHidden();
            case "sortOrder" -> course.getSortOrder();
            case "createdAt" -> course.getCreatedAt();
            case "createdBy" -> course.getCreatedBy();
            case "updatedAt" -> course.getUpdatedAt();
            case "updatedBy" -> course.getUpdatedBy();
            default -> null;
        };
    }

    /** Counts per value of {@code key}, plus ALL (JS countBy). */
    static <T> Map<String, Integer> countBy(List<T> items, Function<T, String> key, Set<String> values) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("ALL", items.size());
        values.forEach(value -> counts.put(value, 0));
        for (T item : items) counts.merge(String.valueOf(key.apply(item)), 1, Integer::sum);
        return counts;
    }

    /** {@code labels[value] ? value : fallback}. */
    private static String enumValue(JsonNode value, Map<String, String> labels, String fallback) {
        return value != null && value.isString() && labels.containsKey(value.asString()) ? value.asString() : fallback;
    }

    private static Iterable<JsonNode> arrayOf(JsonNode value) {
        return value != null && value.isArray() ? value : List.of();
    }

    private static void addText(ArrayNode array, String text) {
        if (!text.isEmpty()) array.add(text);
    }

    private static Long toLong(double value) {
        return value >= Long.MAX_VALUE ? Long.MAX_VALUE : (long) value;
    }

    private static String nn(String value) {
        return value == null ? "" : value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isEmpty();
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }
}
