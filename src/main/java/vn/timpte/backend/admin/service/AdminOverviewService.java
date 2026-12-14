package vn.timpte.backend.admin.service;

import java.util.Map;

/** FN-02 and the admin's shared lists. */
public interface AdminOverviewService {

    /** Value lists, audience icons, courses, post topics and whether data is kept. */
    Map<String, Object> lookups();

    Map<String, Object> badges();

    Map<String, Object> dashboard();
}
