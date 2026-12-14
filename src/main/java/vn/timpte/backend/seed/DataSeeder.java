package vn.timpte.backend.seed;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.databind.node.StringNode;
import vn.timpte.backend.auth.repository.AdminUserRepository;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.content.service.ContentService;

/**
 * Fills an empty database from the seed JSON files (the same files the Node mock serves):
 * each top-level key goes to the module that claims it ({@link SeedContributor}) or becomes
 * site content. Demo customers are moved to "now" so the dashboard looks like a working day.
 */
@Component
@Order(1)
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final Pattern ISO_TIME = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z$");

    private final SeedProperties properties;
    private final List<SeedContributor> contributors;
    private final ContentService contentService;
    private final AdminUserRepository adminUsers;
    private final JsonMapper mapper;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public DataSeeder(SeedProperties properties, List<SeedContributor> contributors, ContentService contentService,
                      AdminUserRepository adminUsers, JsonMapper mapper, TransactionTemplate transaction, Clock clock) {
        this.properties = properties;
        this.contributors = contributors;
        this.contentService = contentService;
        this.adminUsers = adminUsers;
        this.mapper = mapper;
        this.transaction = transaction;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        if ("never".equals(properties.mode())) return;
        if (adminUsers.count() > 0) {
            log.info("[seed] database already has data, nothing loaded");
            return;
        }
        Map<String, JsonNode> data = load();
        if (properties.rebaseDemo()) rebase(data);
        Map<String, SeedContributor> owners = new HashMap<>();
        for (SeedContributor contributor : contributors) for (String name : contributor.collections()) owners.put(name, contributor);
        transaction.executeWithoutResult(status -> data.forEach((name, value) -> {
            SeedContributor owner = owners.get(name);
            if (owner != null) owner.seed(name, value);
            else contentService.replaceAll(name, value);
        }));
        log.info("[seed] {} collections loaded from {}", data.size(), properties.location());
    }

    /** Merges the JSON files (sorted by name); a key defined twice is an error. */
    private Map<String, JsonNode> load() throws IOException {
        String base = properties.location().endsWith("/") ? properties.location() : properties.location() + "/";
        Resource[] files = new PathMatchingResourcePatternResolver().getResources(base + "*.json");
        Arrays.sort(files, Comparator.comparing(Resource::getFilename));
        Map<String, JsonNode> data = new LinkedHashMap<>();
        for (Resource file : files) {
            try (InputStream in = file.getInputStream()) {
                JsonNode root = mapper.readTree(in);
                for (Map.Entry<String, JsonNode> entry : root.properties()) {
                    if (data.containsKey(entry.getKey())) throw new IllegalStateException("Seed key \"" + entry.getKey() + "\" is defined twice (" + file.getFilename() + ")");
                    data.put(entry.getKey(), entry.getValue());
                }
            }
        }
        if (data.isEmpty()) log.warn("[seed] no JSON files found at {}", base);
        return data;
    }

    private void rebase(Map<String, JsonNode> data) {
        Instant anchor = Times.parse(properties.demoAnchor());
        long shift = Math.max(0, clock.millis() - (anchor == null ? clock.millis() : anchor.toEpochMilli()));
        for (String name : properties.rebasedCollections()) {
            if (data.containsKey(name)) data.put(name, shifted(data.get(name), shift));
        }
    }

    private JsonNode shifted(JsonNode value, long shift) {
        if (value.isString() && ISO_TIME.matcher(value.asString()).matches()) {
            return StringNode.valueOf(Times.iso(Instant.parse(value.asString()).plusMillis(shift)));
        }
        if (value.isArray()) {
            ArrayNode out = mapper.createArrayNode();
            value.forEach(item -> out.add(shifted(item, shift)));
            return out;
        }
        if (value.isObject()) {
            ObjectNode out = mapper.createObjectNode();
            value.properties().forEach(entry -> out.set(entry.getKey(), shifted(entry.getValue(), shift)));
            return out;
        }
        return value;
    }
}
