package vn.timpte.backend.auth.dto;

import vn.timpte.backend.auth.entity.AdminUser;

/** The signed-in admin as the admin app shows it. */
public record AdminUserResponse(String id, String email, String fullName, String role) {

    public static AdminUserResponse from(AdminUser user) {
        return new AdminUserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole());
    }
}
