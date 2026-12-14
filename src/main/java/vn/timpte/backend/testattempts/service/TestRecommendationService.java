package vn.timpte.backend.testattempts.service;

import tools.jackson.databind.JsonNode;
import vn.timpte.backend.testattempts.dto.Recommendations;
import vn.timpte.backend.testattempts.dto.TestReference;

/**
 * The grading reference of the placement test, read from the private site content: rubric
 * criteria, comment templates, the course recommendation table and the roadmap plans
 * (BR-25 → BR-27).
 */
public interface TestRecommendationService {

    /**
     * BR-27: courses and roadmap for an overall level and the learner's target.
     * (a) the target is {@code learningNeeds.targetScore}, else the test's default (36 / 50);
     * (b) it is rounded up to a bucket of 30, 36, 43, 50, 59, 65 (above 65 stays 65);
     * (c) a rule fits when its level matches and its target label ("PTE 24-30",
     * "PTE 46 / PTE 50"…) covers the bucket, and it has a group or a 1-1 duration. The roadmap is
     * the first non-urgent plan of the same level and bucket. Without a level: no course, no
     * roadmap.
     */
    Recommendations recommend(String testType, JsonNode learningNeeds, Integer overallLevel);

    /** BR-25: the comment template of a skill (or LEVEL_SUMMARY…) at a level; "" when there is none. */
    JsonNode feedbackTemplate(String testType, String templateKey, int level);

    /**
     * The rubric and templates of a test type for the grading form. 422 VALIDATION_FAILED
     * (testType REQUIRED) for an unknown test type.
     */
    TestReference reference(String testType);
}
