package vn.timpte.backend.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Origins of the website allowed to call the API from the browser (with credentials). */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        if (allowedOrigins == null || allowedOrigins.isEmpty()) allowedOrigins = List.of("http://localhost:5173");
    }
}
