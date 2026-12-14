package vn.timpte.backend.posts.seed;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.posts.entity.Post;
import vn.timpte.backend.posts.repository.PostRepository;
import vn.timpte.backend.seed.SeedContributor;

/** The articles of the seed data (news.json "posts"), with their ids, order and audit fields. */
@Component
public class PostSeed implements SeedContributor {

    private final PostRepository repository;
    private final JsonMapper mapper;
    private final Clock clock;

    public PostSeed(PostRepository repository, JsonMapper mapper, Clock clock) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public Set<String> collections() {
        return Set.of("posts");
    }

    @Override
    public void seed(String collection, JsonNode value) {
        long seq = repository.maxListSeq();
        for (JsonNode item : value) {
            Post post = new Post();
            post.setId(item.path("id").asString());
            post.setListSeq(++seq);
            post.setSlug(text(item, "slug"));
            post.setCategory(text(item, "category"));
            post.setTopic(text(item, "topic"));
            post.setTitle(text(item, "title"));
            post.setExcerpt(text(item, "excerpt"));
            post.setBodyHtml(text(item, "bodyHtml"));
            post.setCoverImageUrl(text(item, "coverImageUrl"));
            post.setCoverVideoUrl(text(item, "coverVideoUrl"));
            post.setAuthorName(text(item, "authorName"));
            post.setIsFeatured(item.hasNonNull("isFeatured") ? item.get("isFeatured").asBoolean() : null);
            post.setFeaturedOrder(item.hasNonNull("featuredOrder") ? item.get("featuredOrder").asInt() : null);
            post.setStatus(text(item, "status"));
            post.setPublishedAt(Times.parse(text(item, "publishedAt")));
            post.setScheduledAt(Times.parse(text(item, "scheduledAt")));
            post.setMetaTitle(text(item, "metaTitle"));
            post.setMetaDescription(text(item, "metaDescription"));
            post.setReadingMinutes(item.hasNonNull("readingMinutes") ? item.get("readingMinutes").asInt() : null);
            post.setViewCount(item.hasNonNull("viewCount") ? item.get("viewCount").asInt() : null);
            post.setMediaItems(item.hasNonNull("mediaItems") ? item.get("mediaItems") : mapper.createArrayNode());
            Instant created = Times.parse(text(item, "createdAt"));
            post.setCreatedAt(created == null ? clock.instant() : created);
            post.setCreatedBy(text(item, "createdBy"));
            Instant updated = Times.parse(text(item, "updatedAt"));
            post.setUpdatedAt(updated == null ? post.getCreatedAt() : updated);
            post.setUpdatedBy(text(item, "updatedBy"));
            post.setDeletedAt(Times.parse(text(item, "deletedAt")));
            repository.save(post);
        }
    }

    private static String text(JsonNode item, String field) {
        JsonNode value = item.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }
}
