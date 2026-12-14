package vn.timpte.backend.security;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Who may call what. Stateless: every admin request carries an OAuth2 bearer token (JWT).
 *
 * <ul>
 *   <li>{@code POST /v1/admin/auth/login}: anyone (it issues the token).</li>
 *   <li>{@code /v1/admin/**}: role ADMIN.</li>
 *   <li>{@code /v1/public/**}, {@code /v1/media/**}: anyone (the website); public forms are rate limited.</li>
 *   <li>Page content {@code /<resource>}: anyone may read; only {@code POST /analyticsEvents} is open
 *       for writing, every other change needs ADMIN.</li>
 * </ul>
 * Paths are relative to the context path {@code /api}.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    public static final String ROLE_ADMIN = "ADMIN";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AdminJwtAuthenticationConverter jwtConverter,
                                                   ApiAuthenticationEntryPoint entryPoint) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/v1/admin/auth/login").permitAll()
                        .requestMatchers("/v1/admin/**").hasRole(ROLE_ADMIN)
                        .requestMatchers("/v1/public/**", "/v1/media/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/*", "/*/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/analyticsEvents").permitAll()
                        .anyRequest().hasRole(ROLE_ADMIN))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter))
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(entryPoint))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(entryPoint).accessDeniedHandler(entryPoint));
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(CorsProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        // X-Attempt-Token: the learner's key of a placement test in progress (public flow).
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Attempt-Token"));
        config.setExposedHeaders(List.of("Content-Disposition"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
