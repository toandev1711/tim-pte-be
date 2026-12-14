package vn.timpte.backend.testquestions.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.hibernate.Length;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.persistence.BaseEntity;
import vn.timpte.backend.common.persistence.JsonNodeConverter;
import vn.timpte.backend.common.util.Times;

/**
 * A question of the placement-test bank (ADMIN_SPEC.md §6.7, FN-05). A question someone
 * already answered is never edited in place: the admin creates a new one and switches the old
 * one off, so earlier attempts keep the question they saw.
 */
@Entity
@Table(name = "test_questions")
public class TestQuestion extends BaseEntity {

    /** Insertion order: the original list order, used to break ties when sorting. */
    @Column(name = "insert_seq")
    private Long insertSeq;

    @Column(length = 64)
    private String code;

    @Column(name = "question_section", length = 32)
    private String section;

    /** ["PTE_24_42", "PTE_43_PLUS"] */
    @Convert(converter = JsonNodeConverter.class)
    @Column(length = Length.LONG32)
    private JsonNode testTypes;

    @Column(length = Length.LONG32)
    private String content;

    /** Reading only: the 4 options; [] otherwise. */
    @Convert(converter = JsonNodeConverter.class)
    @Column(name = "option_texts", length = Length.LONG32)
    private JsonNode options;

    private Integer correctOptionIndex;

    @Column(length = Length.LONG32)
    private String audioUrl;

    private Long sortOrder;

    private Boolean isActive;

    /** The test types as strings (non-string entries are skipped). */
    public List<String> testTypeList() {
        List<String> out = new ArrayList<>();
        if (testTypes != null && testTypes.isArray()) {
            for (JsonNode type : testTypes) if (type.isString()) out.add(type.stringValue());
        }
        return out;
    }

    /** The record as the original API stored it (audit log). */
    public Map<String, Object> snapshot() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", getId());
        out.put("code", code);
        out.put("section", section);
        out.put("testTypes", testTypes);
        out.put("content", content);
        out.put("options", options);
        out.put("correctOptionIndex", correctOptionIndex);
        out.put("audioUrl", audioUrl);
        out.put("sortOrder", sortOrder);
        out.put("isActive", isActive);
        out.put("createdAt", Times.iso(getCreatedAt()));
        out.put("createdBy", getCreatedBy());
        out.put("updatedAt", Times.iso(getUpdatedAt()));
        out.put("updatedBy", getUpdatedBy());
        out.put("deletedAt", Times.iso(getDeletedAt()));
        return out;
    }

    public Long getInsertSeq() {
        return insertSeq;
    }

    public void setInsertSeq(Long insertSeq) {
        this.insertSeq = insertSeq;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        this.section = section;
    }

    public JsonNode getTestTypes() {
        return testTypes;
    }

    public void setTestTypes(JsonNode testTypes) {
        this.testTypes = testTypes;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public JsonNode getOptions() {
        return options;
    }

    public void setOptions(JsonNode options) {
        this.options = options;
    }

    public Integer getCorrectOptionIndex() {
        return correctOptionIndex;
    }

    public void setCorrectOptionIndex(Integer correctOptionIndex) {
        this.correctOptionIndex = correctOptionIndex;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public Long getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Long sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
