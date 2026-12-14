package vn.timpte.backend.testattempts.dto;

import tools.jackson.databind.JsonNode;

/** The learner's own view of the attempt. */
public record GuestAttemptView(String id, String attemptCode, String status, String testType, String targetGroup, String resultChannel,
                               String resultEmail, JsonNode learningNeeds, String submittedAt) {
}
