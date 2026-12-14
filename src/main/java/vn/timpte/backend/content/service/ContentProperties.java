package vn.timpte.backend.content.service;

import java.util.Set;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Content collections the public content API must never serve (they hold grading references),
 * whatever the request.
 */
@ConfigurationProperties(prefix = "app.content")
public record ContentProperties(Set<String> privateCollections) {

    public ContentProperties {
        if (privateCollections == null || privateCollections.isEmpty()) {
            privateCollections = Set.of("rubricCriteria", "feedbackTemplates", "courseRecommendationRules", "roadmapPhases", "roadmapPlans", "auditLogs", "mediaFiles");
        }
    }
}
