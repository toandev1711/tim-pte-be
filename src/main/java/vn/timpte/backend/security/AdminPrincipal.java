package vn.timpte.backend.security;

/** The signed-in admin of a request (from the access token, checked against the database). */
public record AdminPrincipal(String id, String email, String fullName, String role) {
}
