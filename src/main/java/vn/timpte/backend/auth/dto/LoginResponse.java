package vn.timpte.backend.auth.dto;

/** Access token (OAuth2 bearer JWT), when it expires (ISO time) and the admin. */
public record LoginResponse(String accessToken, String tokenType, String expiresAt, AdminUserResponse user) {
}
