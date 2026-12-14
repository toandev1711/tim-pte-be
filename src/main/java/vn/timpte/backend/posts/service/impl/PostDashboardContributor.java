package vn.timpte.backend.posts.service.impl;

import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Component;
import vn.timpte.backend.admin.service.DashboardContributor;
import vn.timpte.backend.posts.service.PostService;

/** FN-02: published / unpublished post counts on the admin dashboard (no navigation badge). */
@Component
public class PostDashboardContributor implements DashboardContributor {

    private final PostService posts;

    public PostDashboardContributor(PostService posts) {
        this.posts = posts;
    }

    @Override
    public Map<String, Object> dashboard(Instant weekStart, Instant previousWeekStart) {
        return posts.stats();
    }
}
