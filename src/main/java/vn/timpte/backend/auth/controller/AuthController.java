package vn.timpte.backend.auth.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.timpte.backend.auth.dto.AdminUserResponse;
import vn.timpte.backend.auth.dto.LoginRequest;
import vn.timpte.backend.auth.dto.LoginResponse;
import vn.timpte.backend.auth.service.AuthService;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.security.CurrentUser;

@RestController
@RequestMapping("/v1/admin/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@RequestBody(required = false) LoginRequest request) {
        return ApiResponse.ok(authService.login(request), "Đăng nhập thành công");
    }

    /** Tokens are not stored: signing out is forgetting the token on the client. */
    @PostMapping("/logout")
    public ApiResponse<Map<String, Boolean>> logout() {
        return ApiResponse.ok(Map.of("ok", true));
    }

    @GetMapping("/me")
    public ApiResponse<AdminUserResponse> me() {
        return ApiResponse.ok(authService.me(CurrentUser.get().id()));
    }
}
