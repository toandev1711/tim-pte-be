package vn.timpte.backend.content.controller;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.content.service.ContentService;

/**
 * Page content of the website ({@code /api/homePage}, {@code /api/faqs?topic=…&_sort=order}…).
 * Reads are public; writes need ADMIN except {@code POST /analyticsEvents} (see SecurityConfig).
 * Names are letters only, so they never collide with {@code /v1/...}.
 */
@RestController
public class ContentController {

    private static final String NAME = "{collection:[a-zA-Z]+}";

    private final ContentService contentService;

    public ContentController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping("/" + NAME)
    public ApiResponse<JsonNode> read(@PathVariable String collection, @RequestParam Map<String, String> params) {
        return ApiResponse.ok(contentService.read(collection, params));
    }

    @GetMapping("/" + NAME + "/{id}")
    public ApiResponse<JsonNode> readItem(@PathVariable String collection, @PathVariable String id) {
        return ApiResponse.ok(contentService.readItem(collection, id));
    }

    @PostMapping("/" + NAME)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<JsonNode> create(@PathVariable String collection, @RequestBody JsonNode body) {
        return ApiResponse.ok(contentService.create(collection, body));
    }

    @PutMapping("/" + NAME)
    public ApiResponse<JsonNode> replaceSingleton(@PathVariable String collection, @RequestBody JsonNode body) {
        return ApiResponse.ok(contentService.update(collection, null, body, false));
    }

    @PatchMapping("/" + NAME)
    public ApiResponse<JsonNode> patchSingleton(@PathVariable String collection, @RequestBody JsonNode body) {
        return ApiResponse.ok(contentService.update(collection, null, body, true));
    }

    @PutMapping("/" + NAME + "/{id}")
    public ApiResponse<JsonNode> replace(@PathVariable String collection, @PathVariable String id, @RequestBody JsonNode body) {
        return ApiResponse.ok(contentService.update(collection, id, body, false));
    }

    @PatchMapping("/" + NAME + "/{id}")
    public ApiResponse<JsonNode> patch(@PathVariable String collection, @PathVariable String id, @RequestBody JsonNode body) {
        return ApiResponse.ok(contentService.update(collection, id, body, true));
    }

    @DeleteMapping("/" + NAME + "/{id}")
    public ApiResponse<Void> delete(@PathVariable String collection, @PathVariable String id) {
        contentService.delete(collection, id);
        return ApiResponse.ok(null);
    }
}
