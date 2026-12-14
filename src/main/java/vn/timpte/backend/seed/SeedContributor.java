package vn.timpte.backend.seed;

import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * A module that loads its own collections of the seed data ({@code mock-server/data/*.json})
 * into its tables. Collections no contributor claims become site content.
 */
public interface SeedContributor {

    /** Top-level keys of the seed data this module owns, e.g. "leads", "leadStatusHistories". */
    Set<String> collections();

    /** Saves {@code value} (usually an array of records, as in the JSON files) of one collection. */
    void seed(String collection, JsonNode value);
}
