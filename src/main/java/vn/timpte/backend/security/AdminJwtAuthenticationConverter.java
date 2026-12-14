package vn.timpte.backend.security;

import java.util.Collection;
import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import vn.timpte.backend.auth.entity.AdminUser;
import vn.timpte.backend.auth.repository.AdminUserRepository;

/**
 * Access token → authentication: the {@code roles} claim becomes {@code ROLE_*} authorities
 * (used by {@code hasRole(...)} rules), and the account is looked up on every request so a
 * disabled or deleted admin is refused at once (FN-01), even with a token that has not expired.
 */
@Component
public class AdminJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final AdminUserRepository users;

    public AdminJwtAuthenticationConverter(AdminUserRepository users) {
        this.users = users;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        AdminUser user = users.findByIdAndDeletedAtIsNull(jwt.getSubject())
                .filter(found -> !Boolean.TRUE.equals(found.getIsDisabled()))
                .orElseThrow(() -> new InvalidBearerTokenException("Tài khoản không còn quyền truy cập."));
        JwtAuthenticationToken token = new JwtAuthenticationToken(jwt, authorities(jwt), user.getId());
        token.setDetails(new AdminPrincipal(user.getId(), user.getEmail(), user.getFullName(), user.getRole()));
        return token;
    }

    private static Collection<GrantedAuthority> authorities(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null) return List.of();
        return roles.stream().<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList();
    }
}
