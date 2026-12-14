package vn.timpte.backend.posts.service;

import java.util.Map;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.response.PageResult;
import vn.timpte.backend.posts.dto.BulkActionResponse;
import vn.timpte.backend.posts.dto.PostAdminResponse;
import vn.timpte.backend.posts.dto.PostExport;
import vn.timpte.backend.posts.dto.PostIdResponse;
import vn.timpte.backend.posts.dto.PostPublicCard;
import vn.timpte.backend.posts.dto.PostPublicDetail;
import vn.timpte.backend.posts.dto.PostViewCountResponse;
import vn.timpte.backend.security.AdminPrincipal;

/**
 * Posts (ADMIN_SPEC.md §6.8, FN-06, FN-07, BR-40 → BR-46, J-01): the admin's articles and the
 * website's news pages. Request bodies are read loosely, as JSON objects.
 */
public interface PostService {

    /**
     * FN-06: posts of one {@code category} (required, else 422), with {@code keyword} (title),
     * {@code status} (effective status, BR-41), {@code sort}, {@code page}, {@code pageSize}.
     * {@code meta.statusCounts} counts the category's posts per effective status, plus ALL.
     */
    PageResult<PostAdminResponse> adminList(Map<String, String> params);

    /** One live post, or 404 POST_NOT_FOUND. */
    PostAdminResponse adminGet(String id);

    /** FN-07: a new post (BR-40, 42, 43, 45, 46, §7.4). */
    PostAdminResponse create(JsonNode body, AdminPrincipal user);

    /** FN-07: replaces the editable fields of a post. */
    PostAdminResponse update(String id, JsonNode body, AdminPrincipal user);

    /** Publishes or unpublishes {@code ids} (status PUBLISHED or DRAFT), with undo (BR-93). */
    BulkActionResponse bulkStatus(JsonNode body, String actorId);

    /** Soft delete (BR-92). */
    PostIdResponse delete(String id, String actorId);

    /** Soft delete of {@code ids}, with undo (BR-93). */
    BulkActionResponse bulkDelete(JsonNode body, String actorId);

    /** BR-95: the posts of {@code ids}, or of {@code filter} (same rules as the list), as CSV rows. */
    PostExport export(JsonNode body);

    /**
     * Website list: published posts only (BR-41), filtered by {@code category}, {@code topic},
     * {@code isFeatured=true} and {@code excludeId}, newest first by default. No body nor outline.
     */
    PageResult<PostPublicCard> publicList(Map<String, String> params);

    /** Website article by slug or id; 404 POST_NOT_FOUND unless published. */
    PostPublicDetail publicGet(String key);

    /** Counts one read of a published post. */
    PostViewCountResponse addView(String id);

    /** FN-02: {@code publishedPostCount} and {@code unpublishedPostCount} (drafts + scheduled). */
    Map<String, Object> stats();
}
