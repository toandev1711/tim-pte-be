package vn.timpte.backend.common.util;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.exception.ErrorDetail;

/**
 * Reads loosely typed request values of the admin forms the way the original (JavaScript) API
 * did, treating a missing field like JSON null (empty text, 0). The JS primitives themselves
 * (trim, Number(), truthiness, number formatting) live in {@link JsCoercion}; this class adds the
 * form-level helpers on top:
 * {@code text()}, {@code String(value ?? '')}, {@code Boolean(value)}, {@code Number(value)},
 * {@code intOrNull()} and {@code idsOf()}. A missing field and JSON {@code null} behave the same.
 */
public final class LooseJson {

    /** JavaScript's white space and line terminators (String.prototype.trim, {@code \s}). */
    public static final String JS_SPACE = JsCoercion.JS_SPACE;

    private LooseJson() {
    }

    /** True for a missing value or JSON null (JS {@code undefined} / {@code null}). */
    public static boolean isNil(JsonNode value) {
        return value == null || value.isNull() || value.isMissingNode();
    }

    /** {@code body} as a JSON object: {} when there is none, 400 when it is not an object (like the JS body reader). */
    public static ObjectNode object(JsonNode body) {
        if (body == null || body.isMissingNode()) return JsonNodeFactory.instance.objectNode();
        if (body instanceof ObjectNode node) return node;
        throw new AppException(ErrorCode.BAD_REQUEST, "Nội dung gửi lên phải là một object JSON.");
    }

    /** {@code value?.[field]}: the field of an object, else null. */
    public static JsonNode get(JsonNode value, String field) {
        return value != null && value.isObject() ? value.get(field) : null;
    }

    /** JS {@code text(value)}: a string trimmed, or "" for anything else. */
    public static String text(JsonNode value) {
        return value != null && value.isString() ? trim(value.asString()) : "";
    }

    /** JS {@code text(value?.[field])}. */
    public static String text(JsonNode value, String field) {
        return text(get(value, field));
    }

    /** JS {@code String.prototype.trim}. */
    public static String trim(String value) {
        return JsCoercion.trim(value);
    }

    /** JS {@code value.slice(0, max)} (UTF-16 units, like Java). */
    public static String slice(String value, int max) {
        return JsCoercion.slice(value, max);
    }

    /** JS {@code text(value).slice(0, max)}. */
    public static String text(JsonNode value, int max) {
        return slice(text(value), max);
    }

    /** JS {@code text(value) || null}. */
    public static String textOrNull(JsonNode value) {
        String text = text(value);
        return text.isEmpty() ? null : text;
    }

    /** JS {@code Boolean(value)}. */
    public static boolean truthy(JsonNode value) {
        return JsCoercion.truthy(value);
    }

    /** JS {@code String(value ?? '')}. */
    public static String string(JsonNode value) {
        if (isNil(value)) return "";
        if (value.isString()) return value.asString();
        if (value.isBoolean()) return value.asBoolean() ? "true" : "false";
        if (value.isNumber()) return numberToString(value.asDouble());
        if (value.isArray()) {
            List<String> parts = new ArrayList<>();
            value.forEach(item -> parts.add(string(item)));
            return String.join(",", parts);
        }
        return "[object Object]";
    }

    /** JS {@code Number(value)} for a present, non-null value (NaN when it is not a number). */
    public static double number(JsonNode value) {
        if (isNil(value)) return 0;
        if (value.isNumber()) return value.asDouble();
        if (value.isBoolean()) return value.asBoolean() ? 1 : 0;
        return stringToNumber(string(value));
    }

    /** JS {@code Number(text)}. */
    public static double stringToNumber(String text) {
        return JsCoercion.number(text);
    }

    /** JS {@code Number.isInteger(x)}. */
    public static boolean isInteger(double value) {
        return JsCoercion.isInteger(value);
    }

    /**
     * JS {@code intOrNull(value, min, max)}: null for a missing value, null or ""; NaN when it is not
     * an integer in [min, max]; else the integer.
     */
    public static Double intOrNull(JsonNode value, double min, double max) {
        if (isNil(value) || (value.isString() && value.asString().isEmpty())) return null;
        double number = number(value);
        if (!isInteger(number) || number < min || number > max) return Double.NaN;
        return number;
    }

    /** {@link #intOrNull(JsonNode, double, double)} without bounds. */
    public static Double intOrNull(JsonNode value) {
        return intOrNull(value, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
    }

    /** True when an {@code intOrNull} result is an integer (not null, not NaN). */
    public static boolean isInteger(Double value) {
        return value != null && isInteger(value.doubleValue());
    }

    /**
     * {@code ids} of a bulk request (JS {@code idsOf}): a non-empty array of strings, duplicates
     * removed in order; else 422 "Chưa chọn mục nào.".
     */
    public static List<String> ids(JsonNode body) {
        JsonNode ids = get(body, "ids");
        boolean valid = ids != null && ids.isArray() && !ids.isEmpty();
        if (valid) for (JsonNode id : ids) valid &= id.isString();
        if (!valid) throw new AppException(ErrorCode.VALIDATION_FAILED, "Chưa chọn mục nào.", List.of(ErrorDetail.of("ids", "REQUIRED")));
        Set<String> unique = new LinkedHashSet<>();
        ids.forEach(id -> unique.add(id.asString()));
        return List.copyOf(unique);
    }

    /**
     * The truthy entries of an object as query parameters, values as JS {@code String(value)}
     * (JS {@code new URLSearchParams(Object.entries(filter ?? {}).filter(([, v]) => v))}): the
     * {@code filter} of an export request.
     */
    public static java.util.Map<String, String> truthyParams(JsonNode filter) {
        java.util.Map<String, String> params = new java.util.LinkedHashMap<>();
        if (filter != null && filter.isObject()) {
            for (java.util.Map.Entry<String, JsonNode> entry : filter.properties()) {
                if (truthy(entry.getValue())) params.putIfAbsent(entry.getKey(), string(entry.getValue()));
            }
        }
        return params;
    }

    /** The items of an array as strings (null for items that are not strings), or an empty list. */
    public static List<String> strings(JsonNode value) {
        List<String> out = new ArrayList<>();
        if (value != null && value.isArray()) value.forEach(item -> out.add(item.isString() ? item.asString() : null));
        return out;
    }

    /** JS {@code Math.round(x)}: the closest integer, halves toward +∞ (same rule as Java's Math.round). */
    public static double round(double value) {
        return Double.isFinite(value) ? (double) Math.round(value) : value;
    }

    /** A JS number for JSON output: a Long when it is whole (prints "2", not "2.0"), else the double. */
    public static Number jsonNumber(double value) {
        return isInteger(value) && Math.abs(value) < 9.007199254740992E15 ? (Number) (long) value : (Number) value;
    }

    /** JS {@code Number.prototype.toString()}. */
    static String numberToString(double value) {
        return JsCoercion.numberToString(value);
    }
}
