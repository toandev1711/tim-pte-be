package vn.timpte.backend.common.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Stores a nested part of a record (lists of sections, roadmaps, answers…) as JSON text, so it
 * works the same on H2, PostgreSQL and MySQL. Map the column as
 * {@code @Convert(converter = JsonNodeConverter.class) @Column(length = Length.LONG32)} (the database's
 * large text type: CLOB on H2, text on PostgreSQL, longtext on MySQL).
 */
@Converter
public class JsonNodeConverter implements AttributeConverter<JsonNode, String> {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(JsonNode value) {
        return value == null || value.isNull() ? null : MAPPER.writeValueAsString(value);
    }

    @Override
    public JsonNode convertToEntityAttribute(String text) {
        return text == null || text.isBlank() ? null : MAPPER.readTree(text);
    }
}
