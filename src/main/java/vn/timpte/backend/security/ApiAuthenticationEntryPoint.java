package vn.timpte.backend.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.response.ApiResponse;

/**
 * 401 / 403 answered by Spring Security (before any controller) in the same {@link ApiResponse}
 * form as every other error, with the messages the admin shows on its login screen.
 */
@Component
public class ApiAuthenticationEntryPoint implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final JsonMapper mapper;

    public ApiAuthenticationEntryPoint(JsonMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e) throws IOException {
        String header = request.getHeader("Authorization");
        String message;
        if (header == null || !header.startsWith("Bearer ")) message = "Vui lòng đăng nhập để tiếp tục.";
        else if (e instanceof InvalidBearerTokenException && e.getMessage() != null && e.getMessage().contains("expired")) message = "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.";
        else if (e instanceof InvalidBearerTokenException && e.getMessage() != null && e.getMessage().startsWith("Tài khoản")) message = e.getMessage();
        else message = "Phiên đăng nhập không hợp lệ, vui lòng đăng nhập lại.";
        write(response, ErrorCode.UNAUTHENTICATED, message);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e) throws IOException {
        write(response, ErrorCode.FORBIDDEN, null);
    }

    private void write(HttpServletResponse response, ErrorCode code, String message) throws IOException {
        response.setStatus(code.status().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        mapper.writeValue(response.getOutputStream(), ApiResponse.error(code, message, List.of()));
    }
}
