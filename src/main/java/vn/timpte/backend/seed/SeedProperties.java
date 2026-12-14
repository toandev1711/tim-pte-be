package vn.timpte.backend.seed;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Loading the demo / initial data.
 *
 * @param mode           {@code if-empty} (default: only into an empty database), {@code never}
 * @param location       where the JSON files are: {@code classpath:seed/} (copied from
 *                       mock-server/data at build time) or a folder, e.g. {@code file:../mock-server/data/}
 * @param rebaseDemo     move the demo customers' timestamps to "now" (like the Node mock)
 * @param demoAnchor     the moment the demo data was written
 * @param rebasedCollections collections whose timestamps are moved
 */
@ConfigurationProperties(prefix = "app.seed")
public record SeedProperties(String mode, String location, boolean rebaseDemo, String demoAnchor, List<String> rebasedCollections) {

    public SeedProperties {
        if (mode == null || mode.isBlank()) mode = "if-empty";
        if (location == null || location.isBlank()) location = "classpath:seed/";
        if (demoAnchor == null || demoAnchor.isBlank()) demoAnchor = "2026-12-14T03:00:00.000Z";
        if (rebasedCollections == null) rebasedCollections = List.of("leads", "leadStatusHistories", "testAttempts", "testAnswers", "testEvaluations");
    }
}
