package vn.timpte.backend.auth.service;

import vn.timpte.backend.auth.dto.AdminUserResponse;
import vn.timpte.backend.auth.dto.LoginRequest;
import vn.timpte.backend.auth.dto.LoginResponse;

/** FN-01: admin sign-in (BR-90: 5 failed attempts lock the email for 15 minutes). */
public interface AuthService {

    LoginResponse login(LoginRequest request);

    AdminUserResponse me(String adminId);
}
