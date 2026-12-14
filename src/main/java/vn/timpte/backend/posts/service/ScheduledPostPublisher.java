package vn.timpte.backend.posts.service;

/**
 * J-01: due scheduled posts become PUBLISHED ({@code publishedAt} = {@code scheduledAt}). Runs every
 * minute, and before the reads that show posts (at most once a minute unless forced), so a post
 * goes live on time even between two runs.
 */
public interface ScheduledPostPublisher {

    /** Publishes the due posts in its own transaction; without {@code force}, at most once a minute. */
    void publishDue(boolean force);
}
