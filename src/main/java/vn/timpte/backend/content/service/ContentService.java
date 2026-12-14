package vn.timpte.backend.content.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import tools.jackson.databind.JsonNode;

/**
 * Site content (the json-server resources of the original mock): collections and singletons of
 * JSON documents. The website reads them through {@code /api/<resource>}; modules read the
 * private reference data (rubric, templates…) through {@link #items(String)}.
 */
public interface ContentService {

    // ----- public content API (json-server compatible) -----

    /** GET /{collection}: the items (filtered / sorted / paged by json-server's params) or the singleton. */
    JsonNode read(String collection, Map<String, String> params);

    JsonNode readItem(String collection, String id);

    JsonNode create(String collection, JsonNode body);

    /** PUT (replace) or PATCH (merge) of an item, or of the singleton when {@code id} is null. */
    JsonNode update(String collection, String id, JsonNode body, boolean merge);

    void delete(String collection, String id);

    // ----- for other modules -----

    /** Every item of a collection, in order (empty when it does not exist). */
    List<JsonNode> items(String collection);

    Optional<JsonNode> singleton(String collection);

    /** Seed / replace a whole collection (array) or singleton (object). */
    void replaceAll(String collection, JsonNode value);
}
