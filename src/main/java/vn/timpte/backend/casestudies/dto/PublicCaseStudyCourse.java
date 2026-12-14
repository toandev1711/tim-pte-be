package vn.timpte.backend.casestudies.dto;

/** The course of a published story; {@code slug} is null when the course is hidden (no page to link to). */
public record PublicCaseStudyCourse(String id, String slug, String name, String programLine) {
}
