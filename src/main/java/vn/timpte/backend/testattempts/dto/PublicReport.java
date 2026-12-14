package vn.timpte.backend.testattempts.dto;

import java.util.List;
import tools.jackson.databind.JsonNode;

/** GET /v1/public/test-reports/:token: the result report sent to the learner (BR-29, BR-30). */
public record PublicReport(
        String attemptCode,
        String fullName,
        String reportGeneratedAt,
        String testType,
        String targetGroup,
        JsonNode targetScore,
        JsonNode requiredSkillScore,
        JsonNode studyPurpose,
        JsonNode examTimeframe,
        List<Skill> skills,
        Integer overallLevel,
        String levelSummary,
        String learningOrientation,
        JsonNode recommendedCourses,
        JsonNode roadmap,
        String disclaimer) {

    public record Skill(String skill, JsonNode level, JsonNode comment, String answersPath) {
    }
}
