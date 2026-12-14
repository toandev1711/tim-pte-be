package vn.timpte.backend.admin.service.impl;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.admin.service.AdminOverviewService;
import vn.timpte.backend.admin.service.DashboardContributor;
import vn.timpte.backend.admin.service.LookupContributor;
import vn.timpte.backend.common.enums.Enums;
import vn.timpte.backend.content.service.ContentService;

@Service
public class AdminOverviewServiceImpl implements AdminOverviewService {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    private final List<DashboardContributor> dashboards;
    private final List<LookupContributor> lookups;
    private final ContentService content;
    private final Clock clock;
    private final boolean persistent;

    public AdminOverviewServiceImpl(List<DashboardContributor> dashboards, List<LookupContributor> lookups, ContentService content,
                                    Clock clock, @Value("${app.persistent:false}") boolean persistent) {
        this.dashboards = dashboards;
        this.lookups = lookups;
        this.content = content;
        this.clock = clock;
        this.persistent = persistent;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> lookups() {
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, Object> enums = new LinkedHashMap<>();
        Enums.ALL.forEach((name, labels) -> enums.put(name, Enums.options(labels)));
        out.put("enums", enums);
        out.put("audienceIcons", Enums.options(Enums.AUDIENCE_ICON));
        out.put("courses", List.of());
        Map<String, Object> topics = new LinkedHashMap<>();
        for (JsonNode category : content.items("postCategories")) {
            topics.put(category.path("id").asString(), category.has("topics") ? category.get("topics") : List.of());
        }
        out.put("postTopics", topics);
        // false on the in-memory demo: changes are lost when the server restarts.
        out.put("persistent", persistent);
        lookups.forEach(contributor -> contributor.contribute(out));
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> badges() {
        Instant[] weeks = weekStarts();
        Map<String, Object> out = new LinkedHashMap<>();
        dashboards.forEach(contributor -> out.putAll(contributor.badges(weeks[0], weeks[1])));
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> dashboard() {
        Instant[] weeks = weekStarts();
        Map<String, Object> out = new LinkedHashMap<>();
        dashboards.forEach(contributor -> out.putAll(contributor.dashboard(weeks[0], weeks[1])));
        return out;
    }

    /** Monday 00:00 (Vietnam time) of this week and of the previous one. */
    private Instant[] weekStarts() {
        LocalDate monday = LocalDate.now(clock.withZone(VIETNAM)).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Instant start = monday.atStartOfDay(VIETNAM).toInstant();
        return new Instant[] {start, monday.minusWeeks(1).atStartOfDay(VIETNAM).toInstant()};
    }
}
