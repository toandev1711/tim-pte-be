package vn.timpte.backend.common.html;

/** One heading of an article: level 2 or 3, its text and its number ("01", "01.2"). */
public record OutlineItem(int level, String text, String number) {
}
