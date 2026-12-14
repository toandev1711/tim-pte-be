package vn.timpte.backend.testattempts.dto;

/** POST /v1/public/test-attempts: the access token is shown once, only its hash is kept. */
public record AttemptCreated(String id, String attemptCode, String attemptAccessToken, String status) {
}
