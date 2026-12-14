package vn.timpte.backend.common.util;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;

/**
 * The loose JavaScript conversions the original API applied to request values, so a body is
 * accepted or refused exactly as before: {@code Number(x)}, {@code String(x)}, truthiness,
 * {@code text()} (JS trim), {@code intOrNull()} and the JSON body reader ({@code readJson}).
 */
public final class JsCoercion {

    /** JavaScript's {@code \s} (and {@code String.prototype.trim}) character class. */
    public static final String JS_SPACE = "\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF";
    private static final Pattern JS_SPACES = Pattern.compile("[" + JS_SPACE + "]+");
    private static final Pattern DECIMAL = Pattern.compile("[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?");
    private static final Pattern HEX = Pattern.compile("0[xX][0-9a-fA-F]+");
    private static final Pattern OCTAL = Pattern.compile("0[oO][0-7]+");
    private static final Pattern BINARY = Pattern.compile("0[bB][01]+");
    private static final int MAX_JSON_BYTES = 2 * 1024 * 1024;
    private static final JsonMapper MAPPER = JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();
    private static final BigInteger MAX_SAFE_INTEGER = BigInteger.valueOf(9_007_199_254_740_991L);

    private JsCoercion() {
    }

    // ----------------------------------------------------------------- request bodies

    /**
     * The JSON body as the original {@code readJson} read it: {} when empty, 413 above 2 MB,
     * 400 BAD_REQUEST when it is not JSON or not an object.
     */
    public static ObjectNode jsonBody(byte[] raw) {
        if (raw == null || raw.length == 0) return MAPPER.createObjectNode();
        if (raw.length > MAX_JSON_BYTES) throw new AppException(ErrorCode.FILE_TOO_LARGE, "Tệp quá lớn.");
        JsonNode value;
        try {
            value = MAPPER.readTree(new String(raw, StandardCharsets.UTF_8));
        } catch (JacksonException e) {
            throw new AppException(ErrorCode.BAD_REQUEST, "Nội dung gửi lên không phải JSON hợp lệ.");
        }
        if (value == null || value.isMissingNode()) throw new AppException(ErrorCode.BAD_REQUEST, "Nội dung gửi lên không phải JSON hợp lệ.");
        if (!value.isObject()) throw new AppException(ErrorCode.BAD_REQUEST, "Nội dung gửi lên phải là một object JSON.");
        return (ObjectNode) value;
    }

    public static ObjectNode emptyObject() {
        return MAPPER.createObjectNode();
    }

    // ----------------------------------------------------------------- values

    /** {@code value[key]} of a JS value: undefined (null here) unless {@code value} is an object or array. */
    public static JsonNode prop(JsonNode value, String key) {
        if (value == null) return null;
        if (value.isObject()) return value.get(key);
        if (value.isArray()) {
            try {
                int index = Integer.parseInt(key);
                return String.valueOf(index).equals(key) && index >= 0 ? value.get(index) : null;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    /** {@code value === undefined}. */
    public static boolean isUndefined(JsonNode value) {
        return value == null || value.isMissingNode();
    }

    /** {@code value === null || value === undefined}. */
    public static boolean isNullish(JsonNode value) {
        return value == null || value.isMissingNode() || value.isNull();
    }

    /** JS truthiness ({@code Boolean(value)}). */
    public static boolean truthy(JsonNode value) {
        if (isNullish(value)) return false;
        if (value.isBoolean()) return value.booleanValue();
        if (value.isNumber()) {
            double number = value.doubleValue();
            return number != 0 && !Double.isNaN(number);
        }
        if (value.isString()) return !value.stringValue().isEmpty();
        return true;
    }

    /** The JS {@code text()} helper: trimmed string, or "" for anything else. */
    public static String text(JsonNode value) {
        return value != null && value.isString() ? trim(value.stringValue()) : "";
    }

    /** {@code text} of a plain string (multipart fields). */
    public static String trim(String value) {
        if (value == null) return "";
        int start = 0;
        int end = value.length();
        while (start < end && isJsSpace(value.charAt(start))) start++;
        while (end > start && isJsSpace(value.charAt(end - 1))) end--;
        return value.substring(start, end);
    }

    /** {@code value.replace(/\s/g, '')}. */
    public static String removeSpaces(String value) {
        return JS_SPACES.matcher(value).replaceAll("");
    }

    public static boolean isJsSpace(char c) {
        return switch (c) {
            case '\t', '\n', '\u000B', '\f', '\r', ' ', ' ', ' ', ' ', ' ', ' ', ' ', '　', '﻿' -> true;
            default -> c >= ' ' && c <= ' ';
        };
    }

    /** {@code value.slice(0, max)} (UTF-16 code units, like JS). */
    public static String slice(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }

    /** {@code String(value)}; "undefined" for a missing value. */
    public static String string(JsonNode value) {
        if (value == null || value.isMissingNode()) return "undefined";
        if (value.isNull()) return "null";
        if (value.isString()) return value.stringValue();
        if (value.isBoolean()) return String.valueOf(value.booleanValue());
        if (value.isNumber()) return numberToString(value.doubleValue());
        if (value.isArray()) {
            StringBuilder out = new StringBuilder();
            int index = 0;
            for (JsonNode element : value) {
                if (index++ > 0) out.append(',');
                if (!isNullish(element)) out.append(string(element));
            }
            return out.toString();
        }
        return "[object Object]";
    }

    /** {@code Number(value)}: NaN when it is not a number; null/undefined give NaN / 0 like JS. */
    public static double number(JsonNode value) {
        if (value == null || value.isMissingNode()) return Double.NaN;
        if (value.isNull()) return 0;
        if (value.isBoolean()) return value.booleanValue() ? 1 : 0;
        if (value.isNumber()) return value.doubleValue();
        if (value.isString()) return number(value.stringValue());
        if (value.isArray()) return number(string(value));
        return Double.NaN;
    }

    /** JS {@code StringToNumber}. */
    public static double number(String raw) {
        String value = trim(raw);
        if (value.isEmpty()) return 0;
        switch (value) {
            case "Infinity", "+Infinity" -> {
                return Double.POSITIVE_INFINITY;
            }
            case "-Infinity" -> {
                return Double.NEGATIVE_INFINITY;
            }
            default -> {
            }
        }
        if (HEX.matcher(value).matches()) return new BigInteger(value.substring(2), 16).doubleValue();
        if (OCTAL.matcher(value).matches()) return new BigInteger(value.substring(2), 8).doubleValue();
        if (BINARY.matcher(value).matches()) return new BigInteger(value.substring(2), 2).doubleValue();
        if (!DECIMAL.matcher(value).matches()) return Double.NaN;
        return Double.parseDouble(value);
    }

    /** {@code Number.isInteger(value)}. */
    public static boolean isInteger(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value) && Math.floor(value) == value;
    }

    /** {@code Number.isInteger} of an {@link #intOrNull} result. */
    public static boolean isInteger(Double value) {
        return value != null && isInteger(value.doubleValue());
    }

    /**
     * The JS {@code intOrNull(value, min, max)}: null for null / undefined / "", NaN for anything
     * that is not an integer in [min, max], else the integer.
     */
    public static Double intOrNull(JsonNode value, double min, double max) {
        if (isNullish(value) || (value.isString() && value.stringValue().isEmpty())) return null;
        double number = number(value);
        if (!isInteger(number) || number < min || number > max) return Double.NaN;
        return number == 0 ? 0d : number;
    }

    public static Double intOrNull(JsonNode value, double min) {
        return intOrNull(value, min, Double.POSITIVE_INFINITY);
    }

    /** An {@link #intOrNull} result as an Integer, or null when it is not an integer. */
    public static Integer toInteger(Double value) {
        return isInteger(value) ? (int) value.doubleValue() : null;
    }

    /** An {@link #intOrNull} result as a Long, or null when it is not an integer. */
    public static Long toLong(Double value) {
        return isInteger(value) ? (long) value.doubleValue() : null;
    }

    /** {@code Number.isSafeInteger} of a string of digits. */
    public static boolean isSafeDigits(String digits) {
        return !digits.isEmpty() && new BigInteger(digits).compareTo(MAX_SAFE_INTEGER) <= 0;
    }

    /**
     * A JS number as JSON writes it: an integral value as Long (so 10 is written "10", not
     * "10.0"), anything else as Double.
     */
    public static Number jsNumber(double value) {
        if (isInteger(value) && Math.abs(value) < 9.2e18) return (long) value;
        return value;
    }

    /** JS {@code Number.prototype.toString()} of a double. */
    public static String numberToString(double value) {
        if (Double.isNaN(value)) return "NaN";
        if (value == 0) return "0";
        if (Double.isInfinite(value)) return value > 0 ? "Infinity" : "-Infinity";
        String sign = value < 0 ? "-" : "";
        BigDecimal decimal = new BigDecimal(Double.toString(Math.abs(value))).stripTrailingZeros();
        String digits = decimal.unscaledValue().toString();
        int k = digits.length();
        int n = k - decimal.scale();
        StringBuilder out = new StringBuilder(sign);
        if (k <= n && n <= 21) {
            out.append(digits).append("0".repeat(n - k));
        } else if (0 < n && n <= 21) {
            out.append(digits, 0, n).append('.').append(digits, n, k);
        } else if (-6 < n && n <= 0) {
            out.append("0.").append("0".repeat(-n)).append(digits);
        } else {
            int exponent = n - 1;
            out.append(digits.charAt(0));
            if (k > 1) out.append('.').append(digits, 1, k);
            out.append('e').append(exponent < 0 ? '-' : '+').append(Math.abs(exponent));
        }
        return out.toString();
    }

    /** A JSON value as a plain Java value for sorting (numbers, strings, booleans; null). */
    public static Object plain(JsonNode value) {
        if (isNullish(value)) return null;
        if (value.isNumber()) return value.doubleValue();
        if (value.isBoolean()) return value.booleanValue();
        if (value.isString()) return value.stringValue();
        return string(value);
    }
}
