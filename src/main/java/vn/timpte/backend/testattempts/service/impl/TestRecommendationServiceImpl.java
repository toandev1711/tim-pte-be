package vn.timpte.backend.testattempts.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.IntNode;
import tools.jackson.databind.node.StringNode;
import vn.timpte.backend.common.enums.Enums;
import vn.timpte.backend.common.enums.PlacementRules;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorDetail;
import vn.timpte.backend.common.util.JsCoercion;
import vn.timpte.backend.common.web.ListQuery;
import vn.timpte.backend.content.service.ContentService;
import vn.timpte.backend.testattempts.dto.Recommendations;
import vn.timpte.backend.testattempts.dto.Recommendations.CourseSuggestion;
import vn.timpte.backend.testattempts.dto.Recommendations.RoadmapPhaseView;
import vn.timpte.backend.testattempts.dto.Recommendations.RoadmapView;
import vn.timpte.backend.testattempts.dto.TestReference;
import vn.timpte.backend.testattempts.service.TestRecommendationService;

@Service
public class TestRecommendationServiceImpl implements TestRecommendationService {

    private static final Pattern RANGE = Pattern.compile("(\\d+)[" + JsCoercion.JS_SPACE + "]*-[" + JsCoercion.JS_SPACE + "]*(\\d+)");
    private static final Pattern NUMBER = Pattern.compile("\\d+");

    private final ContentService content;

    public TestRecommendationServiceImpl(ContentService content) {
        this.content = content;
    }

    @Override
    @Transactional(readOnly = true)
    public Recommendations recommend(String testType, JsonNode learningNeeds, Integer overallLevel) {
        JsonNode given = JsCoercion.prop(learningNeeds, "targetScore");
        Integer fallback = testType == null ? null : PlacementRules.DEFAULT_TARGET.get(testType);
        JsonNode targetScore = !JsCoercion.isNullish(given) ? given : IntNode.valueOf(fallback == null ? 50 : fallback);
        int targetBucket = bucketOf(JsCoercion.number(targetScore));
        if (overallLevel == null) return new Recommendations(targetScore, targetBucket, List.of(), null);

        List<CourseSuggestion> courses = new ArrayList<>();
        for (JsonNode rule : sorted(live("courseRecommendationRules"))) {
            if (!sameLevel(rule.get("level"), overallLevel) || !bucketsOf(rule.get("targetLabel")).contains(targetBucket)) continue;
            if (!JsCoercion.truthy(rule.get("groupDurationText")) && !JsCoercion.truthy(rule.get("oneOnOneDurationText"))) continue;
            courses.add(new CourseSuggestion(rule.get("courseKey"), rule.get("courseName"), rule.get("description"), rule.get("groupDurationText"),
                    rule.get("groupSessionsText"), rule.get("oneOnOneDurationText"), rule.get("oneOnOneSessionsText")));
        }
        JsonNode plan = null;
        for (JsonNode item : sorted(live("roadmapPlans"))) {
            if (sameLevel(item.get("level"), overallLevel) && !JsCoercion.truthy(item.get("isUrgent")) && bucketsOf(item.get("targetLabel")).contains(targetBucket)) {
                plan = item;
                break;
            }
        }
        RoadmapView roadmap = null;
        if (plan != null) {
            JsonNode weeks = plan.get("weeksByPhase");
            List<RoadmapPhaseView> phases = new ArrayList<>();
            for (JsonNode phase : sorted(live("roadmapPhases"))) {
                JsonNode weeksText = JsCoercion.prop(weeks, JsCoercion.string(phase.get("phaseKey")));
                if (!JsCoercion.truthy(weeksText)) continue;
                phases.add(new RoadmapPhaseView(phase.get("courseName"), phase.get("name"), phase.get("description"), weeksText));
            }
            roadmap = new RoadmapView(plan.get("totalWeeksText"), phases);
        }
        return new Recommendations(targetScore, targetBucket, courses, roadmap);
    }

    @Override
    @Transactional(readOnly = true)
    public JsonNode feedbackTemplate(String testType, String templateKey, int level) {
        for (JsonNode item : live("feedbackTemplates")) {
            if (isString(item.get("testType"), testType) && isString(item.get("templateKey"), templateKey) && sameLevel(item.get("level"), level)) {
                JsonNode value = item.get("content");
                return JsCoercion.isNullish(value) ? StringNode.valueOf("") : value;
            }
        }
        return StringNode.valueOf("");
    }

    @Override
    @Transactional(readOnly = true)
    public TestReference reference(String testType) {
        if (testType == null || !Enums.TEST_TYPE.containsKey(testType)) {
            throw AppException.validation(List.of(ErrorDetail.of("testType", "REQUIRED", "Thiếu loại bài test")));
        }
        List<TestReference.Rubric> rubrics = sorted(live("rubricCriteria").stream().filter(item -> isString(item.get("testType"), testType)).toList()).stream()
                .map(item -> new TestReference.Rubric(item.get("id"), item.get("skill"), item.get("taskName"), item.get("graderType"), item.get("levelCriteria")))
                .toList();
        List<TestReference.FeedbackTemplate> templates = live("feedbackTemplates").stream().filter(item -> isString(item.get("testType"), testType))
                .map(item -> new TestReference.FeedbackTemplate(item.get("templateKey"), item.get("level"), item.get("content")))
                .toList();
        return new TestReference(testType, PlacementRules.SKILLS.get(testType), Enums.PROFICIENCY_LEVEL, rubrics, templates);
    }

    // ------------------------------------------------------------------ helpers

    /** Records of a reference collection that are not deleted. */
    private List<JsonNode> live(String collection) {
        return content.items(collection).stream().filter(item -> !JsCoercion.truthy(item.get("deletedAt"))).toList();
    }

    /** By {@code sortOrder}, ascending (stable), like the original {@code sortBy}. */
    private static List<JsonNode> sorted(List<JsonNode> items) {
        List<JsonNode> out = new ArrayList<>(items);
        out.sort((a, b) -> ListQuery.compareValues(JsCoercion.plain(a.get("sortOrder")), JsCoercion.plain(b.get("sortOrder"))));
        return out;
    }

    private static boolean sameLevel(JsonNode value, int level) {
        return value != null && value.isNumber() && value.doubleValue() == level;
    }

    private static boolean isString(JsonNode value, String expected) {
        return value != null && value.isString() && value.stringValue().equals(expected);
    }

    /** BR-27 (b) */
    static int bucketOf(double score) {
        for (int limit : PlacementRules.TARGET_BUCKETS) if (score <= limit) return limit;
        return PlacementRules.TARGET_BUCKETS.getLast();
    }

    /** BR-27 (c): "PTE 24-30" → buckets of every number in the range; "PTE 46 / PTE 50" → {50}. */
    static Set<Integer> bucketsOf(JsonNode label) {
        String text = JsCoercion.string(label);
        Set<Integer> found = new LinkedHashSet<>();
        Matcher range = RANGE.matcher(text);
        while (range.find()) {
            double from = Double.parseDouble(range.group(1));
            double to = Double.parseDouble(range.group(2));
            for (double n = from; n <= to; n += 1) found.add(bucketOf(n));
        }
        Matcher number = NUMBER.matcher(text);
        while (number.find()) found.add(bucketOf(Double.parseDouble(number.group())));
        return found;
    }
}
