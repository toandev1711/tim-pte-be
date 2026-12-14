package vn.timpte.backend.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import vn.timpte.backend.common.persistence.BaseEntity;

/**
 * A staff account of the admin (FN-01). Passwords are stored as scrypt hash + salt (the same
 * format as the seed data, see {@code PasswordHasher}); {@code role} is ADMIN today.
 */
@Entity
@Table(name = "admin_users")
public class AdminUser extends BaseEntity {

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    private String fullName;

    @Column(length = 32)
    private String role;

    @Column(length = 128)
    private String passwordHash;

    @Column(length = 64)
    private String passwordSalt;

    private Boolean isDisabled = false;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getPasswordSalt() {
        return passwordSalt;
    }

    public void setPasswordSalt(String passwordSalt) {
        this.passwordSalt = passwordSalt;
    }

    public Boolean getIsDisabled() {
        return isDisabled;
    }

    public void setIsDisabled(Boolean isDisabled) {
        this.isDisabled = isDisabled;
    }
}
