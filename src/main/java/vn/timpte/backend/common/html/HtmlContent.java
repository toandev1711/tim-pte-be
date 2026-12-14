package vn.timpte.backend.common.html;

import java.util.List;

/**
 * Article bodies: BR-43 (allowed tags), BR-42 (reading time), the computed outline and the
 * cover-video rule. Same results as the original API's {@code html.js}.
 *
 * <p>Allowed: p, h2, h3, strong, em, span (text / background colour), a, ul, ol, li, blockquote,
 * table, figure + iframe (YouTube) or video (.mp4) and br. {@code aside} is the article's highlighted
 * box ("Mẹo từ giáo viên TIM"). No images in the body: an article's pictures are its cover media.
 */
public interface HtmlContent {

    /** BR-43: the sanitised body ("" for null / blank). Images, scripts and event attributes are removed. */
    String sanitizeBody(String html);

    /** Visible text of {@code html}: tags removed, entities decoded, whitespace collapsed. */
    String toText(String html);

    int countWords(String html);

    /** BR-42: max(1, round(words / 200)). */
    int readingMinutes(String html);

    /** H2/H3 of the body in order, numbered "01", "01.1"… */
    List<OutlineItem> outline(String html);

    /** YouTube video id of a watch / youtu.be / embed / shorts link, or null. */
    String youtubeIdOf(String url);

    /** An absolute http(s) URL or a file of the media library, ending in .mp4. */
    boolean isVideoFileUrl(String url);

    /** Cover video: a YouTube link or an .mp4 file. */
    boolean isCoverVideoUrl(String url);
}
