package vn.timpte.backend.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Access tokens (OAuth2 JWT bearer tokens). The API issues them itself at login (HS256 signed
 * with {@code secret}) and validates them as an OAuth2 resource server; {@code issuer} is the
 * {@code iss} claim it writes and requires. To use an external authorization server instead
 * (Keycloak, Auth0…), set {@code spring.security.oauth2.resourceserver.jwt.issuer-uri}.
 *
 * @param secret     at least 32 characters (env {@code APP_JWT_SECRET} in production)
 * @param issuer     {@code iss} claim
 * @param ttlHours   lifetime of a token (FN-01: 8 hours)
 */
@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties(String secret, String issuer, long ttlHours) {

    public JwtProperties {
        if (issuer == null || issuer.isBlank()) issuer = "tim-pte-backend";
        if (ttlHours <= 0) ttlHours = 8;
    }
}
