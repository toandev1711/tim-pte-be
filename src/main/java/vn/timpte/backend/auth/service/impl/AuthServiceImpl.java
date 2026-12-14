package vn.timpte.backend.auth.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.timpte.backend.auth.dto.AdminUserResponse;
import vn.timpte.backend.auth.dto.LoginRequest;
import vn.timpte.backend.auth.dto.LoginResponse;
import vn.timpte.backend.auth.entity.AdminUser;
import vn.timpte.backend.auth.repository.AdminUserRepository;
import vn.timpte.backend.auth.service.AuthService;
import vn.timpte.backend.auth.service.PasswordHasher;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.security.JwtProperties;

@Service
public class AuthServiceImpl implements AuthService {

    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK = Duration.ofMinutes(15);

    private record Failures(int count, Instant lockedUntil) {
    }

    private final AdminUserRepository users;
    private final PasswordHasher passwords;
    private final JwtEncoder encoder;
    private final JwtProperties jwt;
    private final Clock clock;
    private final Map<String, Failures> failures = new ConcurrentHashMap<>();

    public AuthServiceImpl(AdminUserRepository users, PasswordHasher passwords, JwtEncoder encoder, JwtProperties jwt, Clock clock) {
        this.users = users;
        this.passwords = passwords;
        this.encoder = encoder;
        this.jwt = jwt;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String email = request == null || request.email() == null ? "" : request.email().trim().toLowerCase(Locale.ROOT);
        String password = request == null || request.password() == null ? "" : request.password();
        Instant now = clock.instant();
        Failures state = failures.get(email);
        if (state != null && state.lockedUntil() != null && state.lockedUntil().isAfter(now)) {
            throw new AppException(ErrorCode.ACCOUNT_LOCKED);
        }
        AdminUser user = users.findByEmailIgnoreCaseAndDeletedAtIsNull(email).orElse(null);
        if (user == null || !passwords.matches(password, user.getPasswordHash(), user.getPasswordSalt())) {
            int count = (state == null ? 0 : state.count()) + 1;
            failures.put(email, count >= MAX_FAILURES ? new Failures(0, now.plus(LOCK)) : new Failures(count, null));
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (Boolean.TRUE.equals(user.getIsDisabled())) throw new AppException(ErrorCode.ACCOUNT_DISABLED);
        failures.remove(email);

        Instant expiresAt = now.plus(Duration.ofHours(jwt.ttlHours()));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwt.issuer())
                .subject(user.getId())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("email", user.getEmail())
                .claim("name", user.getFullName() == null ? "" : user.getFullName())
                .claim("roles", List.of(user.getRole() == null ? "ADMIN" : user.getRole()))
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new LoginResponse(token, "Bearer", Times.iso(expiresAt), AdminUserResponse.from(user));
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserResponse me(String adminId) {
        return users.findByIdAndDeletedAtIsNull(adminId).map(AdminUserResponse::from)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED, "Tài khoản không còn quyền truy cập."));
    }
}
