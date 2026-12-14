package vn.timpte.backend.posts.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.common.util.Csv;
import vn.timpte.backend.posts.dto.BulkActionResponse;
import vn.timpte.backend.posts.dto.PostAdminResponse;
import vn.timpte.backend.posts.dto.PostExport;
import vn.timpte.backend.posts.dto.PostIdResponse;
import vn.timpte.backend.posts.service.PostService;
import vn.timpte.backend.security.CurrentUser;

/** The admin's articles (ADMIN_SPEC.md §6.8, FN-06, FN-07). */
@RestController
@RequestMapping("/v1/admin/posts")
public class AdminPostController {

    private final PostService posts;
    private final JsonMapper mapper;

    public AdminPostController(PostService posts, JsonMapper mapper) {
        this.posts = posts;
        this.mapper = mapper;
    }

    /** {@code category} (required), {@code keyword}, {@code status}, {@code sort}, {@code page}, {@code pageSize}. */
    @GetMapping
    public ApiResponse<List<PostAdminResponse>> list(@RequestParam Map<String, String> params) {
        return ApiResponse.page(posts.adminList(params));
    }

    @GetMapping("/{id}")
    public ApiResponse<PostAdminResponse> get(@PathVariable String id) {
        return ApiResponse.ok(posts.adminGet(id));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<PostAdminResponse>> create(@RequestBody(required = false) byte[] body) {
        PostAdminResponse post = posts.create(RequestBodies.object(body, mapper), CurrentUser.get());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(post));
    }

    @PutMapping("/{id}")
    public ApiResponse<PostAdminResponse> update(@PathVariable String id, @RequestBody(required = false) byte[] body) {
        return ApiResponse.ok(posts.update(id, RequestBodies.object(body, mapper), CurrentUser.get()));
    }

    /** {@code { ids, status: PUBLISHED | DRAFT }}. */
    @PostMapping("/bulk-status")
    public ApiResponse<BulkActionResponse> bulkStatus(@RequestBody(required = false) byte[] body) {
        return ApiResponse.ok(posts.bulkStatus(RequestBodies.object(body, mapper), CurrentUser.get().id()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<PostIdResponse> delete(@PathVariable String id) {
        return ApiResponse.ok(posts.delete(id, CurrentUser.get().id()));
    }

    /** {@code { ids }}. */
    @PostMapping("/bulk-delete")
    public ApiResponse<BulkActionResponse> bulkDelete(@RequestBody(required = false) byte[] body) {
        return ApiResponse.ok(posts.bulkDelete(RequestBodies.object(body, mapper), CurrentUser.get().id()));
    }

    /** {@code { ids }} or {@code { filter: { category, keyword, status } }} → bai-viet.csv. */
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@RequestBody(required = false) byte[] body) {
        PostExport export = posts.export(RequestBodies.object(body, mapper));
        return Csv.download(export.fileName(), export.header(), export.rows());
    }
}
