package vn.timpte.backend.content.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.timpte.backend.content.entity.ContentDocument;

public interface ContentDocumentRepository extends JpaRepository<ContentDocument, String> {

    List<ContentDocument> findByCollectionOrderByPositionAsc(String collection);

    Optional<ContentDocument> findByCollectionAndDocId(String collection, String docId);

    boolean existsByCollection(String collection);

    @Query("select coalesce(max(d.position), -1) from ContentDocument d where d.collection = ?1")
    int maxPosition(String collection);
}
