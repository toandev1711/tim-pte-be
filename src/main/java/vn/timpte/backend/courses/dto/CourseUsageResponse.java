package vn.timpte.backend.courses.dto;

/** Live records pointing at a course (BR-62). */
public record CourseUsageResponse(long caseStudies, long featuredStudents) {
}
