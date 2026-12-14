package vn.timpte.backend.courses.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** The few fields other modules and the admin pickers need ({@code lookups.courses}). */
public record CourseSummary(String id, String slug, String name, String courseGroup, String programLine,
                            @JsonProperty("isHidden") boolean isHidden) {
}
