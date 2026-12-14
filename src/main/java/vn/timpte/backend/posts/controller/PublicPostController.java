package vn.timpte.backend.posts.controller;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.posts.dto.PostPublicCard;
import vn.timpte.backend.posts.dto.PostPublicDetail;
import vn.timpte.backend.posts.dto.PostViewCountResponse;
import vn.timpte.backend.posts.service.PostService;

/** The website's news pages: published posts only. */
@RestController
@RequestMapping("/v1/public/posts")
public class PublicPostController {

    private final PostService posts;
    private final JsonMapper mapper;

    public PublicPostController(PostService posts, JsonMapper mapper) {
        this.posts = posts;
        this.mapper = mapper;
    }

    /** {@code category}, {@code topic}, {@code isFeatured=true}, {@code excludeId}, {@code sort} (default publishedAt:desc), paging. */
    @GetMapping
    public ApiResponse<List<PostPublicCard>> list(@RequestParam Map<String, String> params) {
        return ApiResponse.page(posts.publicList(params));
    }

    /** By slug or id. */
    @GetMapping("/{key}")
    public ApiResponse<PostPublicDetail> get(@PathVariable String key) {
        return ApiResponse.ok(posts.publicGet(key));
    }

    @PostMapping("/{id}/views")
    public ApiResponse<PostViewCountResponse> addView(@PathVariable String id, @RequestBody(required = false) byte[] body) {
        RequestBodies.object(body, mapper);
        return ApiResponse.ok(posts.addView(id));
    }
}
