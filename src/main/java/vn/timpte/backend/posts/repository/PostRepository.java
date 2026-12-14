package vn.timpte.backend.posts.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.timpte.backend.posts.entity.Post;

public interface PostRepository extends JpaRepository<Post, String> {

    /** Every post, deleted ones included, in the order they were added. */
    List<Post> findAllByOrderByListSeqAsc();

    /** Live posts in the order they were added. */
    List<Post> findByDeletedAtIsNullOrderByListSeqAsc();

    Optional<Post> findByIdAndDeletedAtIsNull(String id);

    /** J-01: live scheduled posts whose time has come. */
    List<Post> findByStatusAndScheduledAtLessThanEqualAndDeletedAtIsNullOrderByListSeqAsc(String status, Instant at);

    @Query("select coalesce(max(p.listSeq), 0) from Post p")
    long maxListSeq();
}
