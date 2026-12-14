package vn.timpte.backend.admin.service;

import java.util.Map;

/** Adds a module's lists to GET /v1/admin/lookups (e.g. the course module adds "courses"). */
public interface LookupContributor {

    void contribute(Map<String, Object> lookups);
}
