package vn.timpte.backend.courses.service.impl;

import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.courses.dto.CourseResponse;
import vn.timpte.backend.courses.dto.CourseSummary;
import vn.timpte.backend.courses.dto.CourseUsageResponse;
import vn.timpte.backend.courses.dto.PublicCourseResponse;
import vn.timpte.backend.courses.entity.Course;

/** Entity → response mapping of the course module (call inside a transaction). */
final class CourseViews {

    private CourseViews() {
    }

    /** The admin view; {@code usage} is null for audit snapshots. */
    static CourseResponse admin(Course c, CourseUsageResponse usage) {
        return new CourseResponse(c.getId(), c.getSlug(), c.getName(), c.getCourseGroup(), c.getProgramLine(), c.getLevelLabel(),
                c.getCertificatePurpose(), c.getKicker(), c.getTags(), c.getShortDescription(), c.getObjective(), c.getEntryScoreText(),
                c.getExitScoreText(), c.getDurationText(), c.getTuitionFee(), c.getCoverImageUrl(), c.getDurationMode(),
                c.getDurationTargets(), c.getDurationMatrix(), c.getDurationNote(), c.getAudiences(), c.getStages(), c.getOutcomes(),
                c.getFaqs(), c.getIsHidden(), c.getSortOrder(), Times.iso(c.getCreatedAt()), c.getCreatedBy(), Times.iso(c.getUpdatedAt()),
                c.getUpdatedBy(), Times.iso(c.getDeletedAt()), usage);
    }

    /** BR-60: what the website may see. */
    static PublicCourseResponse publicView(Course c) {
        return new PublicCourseResponse(c.getId(), c.getSlug(), c.getName(), c.getCourseGroup(), c.getProgramLine(), c.getLevelLabel(),
                c.getCertificatePurpose(), c.getKicker(), c.getTags(), c.getShortDescription(), c.getObjective(), c.getEntryScoreText(),
                c.getExitScoreText(), c.getDurationText(), c.getCoverImageUrl(), c.getDurationMode(), c.getDurationTargets(),
                c.getDurationMatrix(), c.getDurationNote(), c.getAudiences(), c.getStages(), c.getOutcomes(), c.getFaqs(), c.getSortOrder(),
                Times.iso(c.getCreatedAt()), Times.iso(c.getUpdatedAt()));
    }

    static CourseSummary summary(Course c) {
        return new CourseSummary(c.getId(), c.getSlug(), c.getName(), c.getCourseGroup(), c.getProgramLine(), c.getIsHidden());
    }
}
