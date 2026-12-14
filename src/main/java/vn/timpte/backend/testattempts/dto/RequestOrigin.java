package vn.timpte.backend.testattempts.dto;

/**
 * Request headers the report links fall back on when no site address ({@code app.web-base-url})
 * is configured: X-Forwarded-Host / X-Forwarded-Proto, then Origin, then Referer.
 */
public record RequestOrigin(String forwardedHost, String forwardedProto, String origin, String referer) {
}
