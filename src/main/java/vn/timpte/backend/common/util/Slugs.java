package vn.timpte.backend.common.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * BR-46: lower case, Vietnamese marks removed, {@code đ} → {@code d}, anything else → {@code -},
 * trimmed, at most 60 characters; {@code -2}, {@code -3}… when taken.
 */
public final class Slugs {

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");

    private Slugs() {
    }

    public static String slugify(String text) {
        if (text == null) return "";
        String value = text.toLowerCase(Locale.ROOT).replace('đ', 'd');
        value = MARKS.matcher(Normalizer.normalize(value, Normalizer.Form.NFD)).replaceAll("");
        value = NON_ALNUM.matcher(value).replaceAll("-").replaceAll("^-+|-+$", "");
        if (value.length() > 60) value = value.substring(0, 60);
        return value.replaceAll("-+$", "");
    }

    /** {@code slugify(text)} (or "muc-moi"), with -2, -3… appended while it is in {@code taken}. */
    public static String unique(String text, Set<String> taken) {
        String base = slugify(text);
        if (base.isEmpty()) base = "muc-moi";
        if (!taken.contains(base)) return base;
        for (int n = 2; ; n++) {
            String suffix = "-" + n;
            String head = base.length() > 60 - suffix.length() ? base.substring(0, 60 - suffix.length()) : base;
            String candidate = head + suffix;
            if (!taken.contains(candidate)) return candidate;
        }
    }

    /** Lower-case, unaccented text for keyword search ("Nguyễn Văn" → "nguyen van"). */
    public static String searchable(String text) {
        return slugify(text).replace('-', ' ');
    }
}
