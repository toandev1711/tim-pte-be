package vn.timpte.backend.courses.seed;

import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.courses.entity.Course;
import vn.timpte.backend.courses.repository.CourseRepository;
import vn.timpte.backend.seed.SeedContributor;

/** The courses of the seed data (courses.json), with their ids and audit fields. */
@Component
public class CourseSeed implements SeedContributor {

    private final CourseRepository repository;

    public CourseSeed(CourseRepository repository) {
        this.repository = repository;
    }

    @Override
    public Set<String> collections() {
        return Set.of("courses");
    }

    @Override
    public void seed(String collection, JsonNode value) {
        long seq = repository.maxSeq();
        for (JsonNode item : value) {
            Course course = new Course();
            course.setId(item.path("id").asString());
            course.setSeq(++seq);
            course.setSlug(item.path("slug").asString(null));
            course.setName(item.path("name").asString(""));
            course.setCourseGroup(item.path("courseGroup").asString(null));
            course.setProgramLine(item.path("programLine").asString(null));
            course.setLevelLabel(item.path("levelLabel").asString(""));
            course.setCertificatePurpose(item.path("certificatePurpose").asString(""));
            course.setKicker(item.path("kicker").asString(""));
            course.setTags(json(item, "tags", true));
            course.setShortDescription(item.path("shortDescription").asString(""));
            course.setObjective(item.path("objective").asString(""));
            course.setEntryScoreText(item.path("entryScoreText").asString(""));
            course.setExitScoreText(item.path("exitScoreText").asString(""));
            course.setDurationText(item.path("durationText").asString(""));
            course.setTuitionFee(item.path("tuitionFee").isNumber() ? item.path("tuitionFee").asLong() : null);
            course.setCoverImageUrl(item.path("coverImageUrl").asString(null));
            course.setDurationMode(item.path("durationMode").asString("MATRIX"));
            course.setDurationTargets(json(item, "durationTargets", true));
            course.setDurationMatrix(json(item, "durationMatrix", false));
            course.setDurationNote(item.path("durationNote").asString(""));
            course.setAudiences(json(item, "audiences", true));
            course.setStages(json(item, "stages", true));
            course.setOutcomes(json(item, "outcomes", true));
            course.setFaqs(json(item, "faqs", true));
            course.setIsHidden(item.path("isHidden").asBoolean(false));
            course.setSortOrder(item.path("sortOrder").isNumber() ? item.path("sortOrder").asInt() : null);
            course.setCreatedAt(Times.parse(item.path("createdAt").asString(null)));
            course.setCreatedBy(item.path("createdBy").asString(null));
            course.setUpdatedAt(Times.parse(item.path("updatedAt").asString(null)));
            course.setUpdatedBy(item.path("updatedBy").asString(null));
            course.setDeletedAt(Times.parse(item.path("deletedAt").asString(null)));
            repository.save(course);
        }
    }

    private static JsonNode json(JsonNode item, String field, boolean array) {
        JsonNode value = item.get(field);
        if (value != null && !value.isNull()) return value;
        return array ? JsonNodeFactory.instance.arrayNode() : JsonNodeFactory.instance.objectNode();
    }
}
