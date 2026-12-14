package vn.timpte.backend.auth.dto;

/** Body of POST /v1/admin/auth/login. */
public record LoginRequest(String email, String password) {
}
