package vn.timpte.backend.common.util;

import tools.jackson.databind.JsonNode;

/** Small helpers to read loosely typed request values the way the API always has. */
public final class Texts {

    private Texts() {
    }

    /** Trimmed string (JS trim, non-breaking spaces included), or "" for null / non-text. */
    public static String text(Object value) {
        return value instanceof String s ? JsCoercion.trim(s) : "";
    }

    /** Trimmed text of a JSON field, or "" when missing or not a string. */
    public static String text(JsonNode node, String field) {
        if (node == null) return "";
        JsonNode value = node.get(field);
        return value != null && value.isString() ? JsCoercion.trim(value.asString()) : "";
    }

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /** Null when blank, else the trimmed value. */
    public static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }
}
