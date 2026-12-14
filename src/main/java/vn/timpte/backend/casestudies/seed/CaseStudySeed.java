package vn.timpte.backend.casestudies.seed;

import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import vn.timpte.backend.casestudies.entity.CaseStudy;
import vn.timpte.backend.casestudies.repository.CaseStudyRepository;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.seed.SeedContributor;

/** The stories of the seed data (case-studies.json), with their ids and audit fields. {@code caseStudyGoals} stays site content. */
@Component
public class CaseStudySeed implements SeedContributor {

    private final CaseStudyRepository repository;

    public CaseStudySeed(CaseStudyRepository repository) {
        this.repository = repository;
    }

    @Override
    public Set<String> collections() {
        return Set.of("caseStudies");
    }

    @Override
    public void seed(String collection, JsonNode value) {
        long seq = repository.maxSeq();
        for (JsonNode item : value) {
            CaseStudy c = new CaseStudy();
            c.setId(item.path("id").asString());
            c.setSeq(++seq);
            c.setSlug(item.path("slug").asString(null));
            c.setStatus(item.path("status").asString("DRAFT"));
            c.setIsVerified(item.path("isVerified").asBoolean(false));
            c.setHasConsent(item.path("hasConsent").asBoolean(false));
            c.setIsFeatured(item.path("isFeatured").asBoolean(false));
            c.setPublishedAt(Times.parse(item.path("publishedAt").asString(null)));
            c.setStudentName(item.path("studentName").asString(""));
            c.setFeaturedStudentId(item.path("featuredStudentId").asString(null));
            c.setStudentProfile(item.path("studentProfile").asString(""));
            c.setSegmentTag(item.path("segmentTag").asString(""));
            c.setStudyPurpose(item.path("studyPurpose").asString(null));
            c.setHeadline(item.path("headline").asString(""));
            c.setIntro(item.path("intro").asString(""));
            c.setCourseId(item.path("courseId").asString(null));
            c.setStartScore(integer(item, "startScore"));
            c.setTargetScore(integer(item, "targetScore"));
            c.setResultScore(integer(item, "resultScore"));
            c.setStudyDurationText(item.path("studyDurationText").asString(""));
            c.setPhotoUrl(item.path("photoUrl").asString(null));
            c.setTeacherName(item.path("teacherName").asString(""));
            c.setContext(item.path("context").asString(""));
            c.setFirstConsultQuote(item.path("firstConsultQuote").asString(""));
            c.setStruggles(json(item, "struggles", true));
            c.setAssessment(json(item, "assessment", false));
            c.setSolutions(json(item, "solutions", true));
            c.setMockScores(json(item, "mockScores", true));
            c.setMilestones(json(item, "milestones", true));
            c.setSubScores(json(item, "subScores", false));
            c.setResultSummary(item.path("resultSummary").asString(""));
            c.setScoreReportImageUrl(item.path("scoreReportImageUrl").asString(null));
            c.setTestimonials(json(item, "testimonials", true));
            c.setCreatedAt(Times.parse(item.path("createdAt").asString(null)));
            c.setCreatedBy(item.path("createdBy").asString(null));
            c.setUpdatedAt(Times.parse(item.path("updatedAt").asString(null)));
            c.setUpdatedBy(item.path("updatedBy").asString(null));
            c.setDeletedAt(Times.parse(item.path("deletedAt").asString(null)));
            repository.save(c);
        }
    }

    private static Integer integer(JsonNode item, String field) {
        JsonNode value = item.get(field);
        return value != null && value.isNumber() ? value.asInt() : null;
    }

    private static JsonNode json(JsonNode item, String field, boolean array) {
        JsonNode value = item.get(field);
        if (value != null && !value.isNull()) return value;
        return array ? JsonNodeFactory.instance.arrayNode() : JsonNodeFactory.instance.objectNode();
    }
}
