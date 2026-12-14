package vn.timpte.backend.content.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.Length;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.persistence.JsonNodeConverter;

/**
 * One document of the site content: an item of a collection (an FAQ, a section of the about
 * page…) or the single document of a singleton (the home page, the navigation). The content is
 * edited as a whole and only read by the website, so it is kept as JSON ({@code data}, which
 * includes the item's own {@code id}); {@code position} keeps the seed order.
 *
 * <p>Some private reference data of the placement test (rubric, feedback templates, course
 * rules, roadmaps) is kept here too; the content API never serves those collections.
 */
@Entity
@Table(name = "content_documents", indexes = @Index(name = "idx_content_collection", columnList = "collection, sort_position"))
public class ContentDocument {

    /** "{collection}/{docId}" ("homePage/_" for a singleton). */
    @Id
    @Column(name = "doc_key", length = 200)
    private String key;

    @Column(nullable = false, length = 64)
    private String collection;

    /** The item's id as text; "_" for a singleton. */
    @Column(nullable = false, length = 128)
    private String docId;

    private boolean singleton;

    @Column(name = "sort_position")
    private int position;

    @Column(length = Length.LONG32)
    @Convert(converter = JsonNodeConverter.class)
    private JsonNode data;

    private Instant updatedAt;

    public static final String SINGLETON_ID = "_";

    public static String keyOf(String collection, String docId) {
        return collection + "/" + docId;
    }

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getCollection() {
        return collection;
    }

    public void setCollection(String collection) {
        this.collection = collection;
    }

    public String getDocId() {
        return docId;
    }

    public void setDocId(String docId) {
        this.docId = docId;
    }

    public boolean isSingleton() {
        return singleton;
    }

    public void setSingleton(boolean singleton) {
        this.singleton = singleton;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public JsonNode getData() {
        return data;
    }

    public void setData(JsonNode data) {
        this.data = data;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
