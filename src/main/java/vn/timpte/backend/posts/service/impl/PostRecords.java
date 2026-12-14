package vn.timpte.backend.posts.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.posts.entity.Post;

/** What the posts classes share: the entity name, statuses and the stored form of a post for the audit log. */
final class PostRecords {

    /** Entity type of the audit log and of undo snapshots. */
    static final String ENTITY = "posts";
    static final String PUBLISHED = "PUBLISHED";
    static final String SCHEDULED = "SCHEDULED";
    static final String DRAFT = "DRAFT";
    /** Actor of the scheduled publication (J-01). */
    static final String SYSTEM = "SYSTEM";

    private PostRecords() {
    }

    /** "Now" with the millisecond precision of the stored timestamps. */
    static Instant now(Clock clock) {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }

    /** BR-41: a scheduled post whose time has come counts as published. */
    static String effectiveStatus(Post post, Instant now) {
        return SCHEDULED.equals(post.getStatus()) && post.getScheduledAt() != null && !post.getScheduledAt().isAfter(now) ? PUBLISHED : post.getStatus();
    }

    /** The stored fields of a post (audit log before / after). */
    static Map<String, Object> snapshot(Post post) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", post.getId());
        out.put("slug", post.getSlug());
        out.put("category", post.getCategory());
        out.put("topic", post.getTopic());
        out.put("title", post.getTitle());
        out.put("excerpt", post.getExcerpt());
        out.put("bodyHtml", post.getBodyHtml());
        out.put("coverImageUrl", post.getCoverImageUrl());
        out.put("coverVideoUrl", post.getCoverVideoUrl());
        out.put("authorName", post.getAuthorName());
        out.put("isFeatured", post.getIsFeatured());
        out.put("featuredOrder", post.getFeaturedOrder());
        out.put("status", post.getStatus());
        out.put("publishedAt", Times.iso(post.getPublishedAt()));
        out.put("scheduledAt", Times.iso(post.getScheduledAt()));
        out.put("metaTitle", post.getMetaTitle());
        out.put("metaDescription", post.getMetaDescription());
        out.put("readingMinutes", post.getReadingMinutes());
        out.put("viewCount", post.getViewCount());
        out.put("mediaItems", post.getMediaItems());
        out.put("createdAt", Times.iso(post.getCreatedAt()));
        out.put("createdBy", post.getCreatedBy());
        out.put("updatedAt", Times.iso(post.getUpdatedAt()));
        out.put("updatedBy", post.getUpdatedBy());
        out.put("deletedAt", Times.iso(post.getDeletedAt()));
        return out;
    }
}
