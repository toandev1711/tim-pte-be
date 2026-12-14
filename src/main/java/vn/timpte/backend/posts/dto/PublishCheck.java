package vn.timpte.backend.posts.dto;

/** One item of the publish checklist (BR-44): a PublishCheck value and whether the post meets it. */
public record PublishCheck(String key, boolean passed) {
}
