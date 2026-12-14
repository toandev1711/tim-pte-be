package vn.timpte.backend.common.web;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import vn.timpte.backend.common.util.JsCoercion;

/**
 * Paging, sorting and keyword of a list request (BR-91): {@code page} (from 1), {@code pageSize}
 * (default 10, at most 100), {@code sort=field:asc|desc} and {@code keyword}.
 */
public record ListQuery(int page, int pageSize, String sortField, boolean sortDesc, String keyword) {

    private static final Collator VI = Collator.getInstance(Locale.forLanguageTag("vi"));
    private static final Collator VI_PRIMARY = primary();

    private static Collator primary() {
        Collator collator = (Collator) VI.clone();
        collator.setStrength(Collator.PRIMARY);
        return collator;
    }

    public static ListQuery from(Map<String, String> params, String defaultSort) {
        int page = Math.max(1, parseInt(params.get("page"), 1));
        int pageSize = Math.min(100, Math.max(1, parseInt(params.get("pageSize"), 10)));
        String sort = params.getOrDefault("sort", "");
        if (sort.isBlank()) sort = defaultSort;
        String[] parts = sort.split(":", 2);
        String keyword = JsCoercion.trim(params.getOrDefault("keyword", ""));
        return new ListQuery(page, pageSize, parts[0], parts.length < 2 || !"asc".equals(parts[1]), keyword);
    }

    /** JS {@code Number.parseInt(value, 10) || fallback}: leading digits count ("3.7" is 3), 0 or none give the fallback. */
    private static int parseInt(String value, int fallback) {
        if (value == null) return fallback;
        String text = JsCoercion.trim(value);
        int end = text.startsWith("-") || text.startsWith("+") ? 1 : 0;
        int digitsStart = end;
        while (end < text.length() && Character.isDigit(text.charAt(end)) && text.charAt(end) < 128) end++;
        if (end == digitsStart) return fallback;
        try {
            long parsed = Long.parseLong(text.substring(0, end));
            if (parsed == 0) return fallback;
            return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, parsed));
        } catch (NumberFormatException e) {
            return text.startsWith("-") ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        }
    }

    /**
     * Sorts like the original API: numbers numerically, everything else as Vietnamese text,
     * missing values as "". {@code field} reads the sort field of an item.
     */
    public <T> List<T> sort(List<T> items, Function<T, Object> field) {
        Comparator<T> order = (a, b) -> compareValues(field.apply(a), field.apply(b));
        List<T> sorted = new ArrayList<>(items);
        sorted.sort(sortDesc ? order.reversed() : order);
        return sorted;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static int compareValues(Object x, Object y) {
        if (x instanceof Number nx && y instanceof Number ny) return Double.compare(nx.doubleValue(), ny.doubleValue());
        // Timestamps, booleans…: their natural order (strings go through the Vietnamese collator).
        if (x != null && y != null && x.getClass() == y.getClass() && !(x instanceof String) && x instanceof Comparable cx) {
            return cx.compareTo(y);
        }
        return compareText(x == null ? "" : String.valueOf(x), y == null ? "" : String.valueOf(y));
    }

    /**
     * Vietnamese text order of the original API ({@code localeCompare(…, 'vi')}, ICU). Java's
     * collator ignores spaces and punctuation, whereas ICU sorts them before digits and letters
     * ("1 tháng" before "10 tuần", "a-b" before "ab"). So the text is compared piece by piece:
     * runs of letters and digits through the collator at primary strength, each space or
     * punctuation mark as lower than any letter. When every piece is equal at that level, the
     * full collator settles accents and case.
     */
    public static int compareText(String x, String y) {
        List<String> a = pieces(x);
        List<String> b = pieces(y);
        for (int i = 0; i < Math.min(a.size(), b.size()); i++) {
            String p = a.get(i);
            String q = b.get(i);
            boolean pv = isVariable(p);
            boolean qv = isVariable(q);
            int result;
            if (pv && qv) {
                result = Integer.compare(variableRank(p.charAt(0)), variableRank(q.charAt(0)));
            } else if (pv != qv) {
                result = pv ? -1 : 1;
            } else {
                result = VI_PRIMARY.compare(p, q);
            }
            if (result != 0) return result;
        }
        if (a.size() != b.size()) return Integer.compare(a.size(), b.size());
        return VI.compare(x, y);
    }

    /** Runs of letters / digits / combining marks, and every other character on its own. */
    private static List<String> pieces(String text) {
        List<String> out = new ArrayList<>();
        int start = -1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean word = Character.isLetterOrDigit(c) || Character.getType(c) == Character.NON_SPACING_MARK
                    || Character.getType(c) == Character.COMBINING_SPACING_MARK || Character.isSurrogate(c);
            if (word) {
                if (start < 0) start = i;
                continue;
            }
            if (start >= 0) out.add(text.substring(start, i));
            start = -1;
            out.add(String.valueOf(c));
        }
        if (start >= 0) out.add(text.substring(start));
        return out;
    }

    private static boolean isVariable(String piece) {
        return piece.length() == 1 && !Character.isLetterOrDigit(piece.charAt(0)) && !Character.isSurrogate(piece.charAt(0));
    }

    /** Punctuation and symbols in ICU's (CLDR root) order, as the original API sorted them. */
    private static final String ICU_ASCII_ORDER = "_-\u2013\u2014,;:!?.\u2026\u00B7'\u2018\u2019\"\u201C\u201D\u00AB\u00BB()[]{}\u00A7\u00B6@*/\\&#%\u2022`^\u00B0\u00A9\u00AE+\u00F7\u00D7<=>|~\u00A2$\u00A3\u00A5\u20AC\u2122";

    /** ICU's order of the "variable" characters: white space, punctuation, then symbols. */
    private static int variableRank(char c) {
        if (Character.isWhitespace(c) || Character.isSpaceChar(c)) return 0;
        int ascii = ICU_ASCII_ORDER.indexOf(c);
        if (ascii >= 0) return 10 + ascii;
        return switch (Character.getType(c)) {
            case Character.CONNECTOR_PUNCTUATION, Character.DASH_PUNCTUATION, Character.START_PUNCTUATION,
                 Character.END_PUNCTUATION, Character.INITIAL_QUOTE_PUNCTUATION, Character.FINAL_QUOTE_PUNCTUATION,
                 Character.OTHER_PUNCTUATION -> 1_000 + c;
            default -> 100_000 + c;
        };
    }
}
