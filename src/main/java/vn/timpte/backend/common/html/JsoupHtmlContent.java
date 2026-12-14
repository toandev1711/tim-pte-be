package vn.timpte.backend.common.html;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.CDataNode;
import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Component;

/**
 * {@link HtmlContent} on jsoup. The sanitiser walks jsoup's tree and writes it back the way the
 * original API's sanitize-html configuration does (same allowed tags, attributes, URL schemes,
 * colours, tag renames and serialisation: {@code <br />}, {@code &quot;} in attributes…).
 *
 * <p>jsoup builds an HTML5 tree, where sanitize-html streams htmlparser2's tags. Elements the HTML5
 * tree builder adds on its own (an implied {@code tbody}, formatting elements it re-opens) are
 * therefore written as their content only, which is what htmlparser2 produces. Well-formed markup
 * (the editor's output) gives the same result; badly nested markup may still be repaired a little
 * differently, but never lets a disallowed tag, attribute or URL through.
 */
@Component
public class JsoupHtmlContent implements HtmlContent {

    /** JavaScript's {@code \s} (and what {@code String.prototype.trim} removes). */
    private static final String JS_SPACE = "\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF";
    private static final Pattern SPACES = Pattern.compile("[" + JS_SPACE + "]+");

    private static final Set<String> ALLOWED_TAGS = Set.of("p", "br", "h2", "h3", "strong", "em", "span", "a", "ul", "ol", "li", "blockquote",
            "aside", "table", "colgroup", "col", "thead", "tbody", "tr", "th", "td", "figure", "iframe", "video");
    private static final Map<String, List<String>> ALLOWED_ATTRIBUTES = Map.of(
            "a", List.of("href", "target", "rel"),
            "span", List.of("style"),
            "iframe", List.of("src", "title", "allowfullscreen"),
            "video", List.of("src", "controls"),
            "th", List.of("colspan", "rowspan"),
            "td", List.of("colspan", "rowspan"));
    /** Old editors write b / i / h1 / h4: the formatting is kept under the allowed names. */
    private static final Map<String, String> RENAMED = Map.of("b", "strong", "i", "em", "h1", "h2", "h4", "h3");
    /** Dropped together with their content. */
    private static final Set<String> NON_TEXT_TAGS = Set.of("script", "style", "textarea", "option", "xmp");
    private static final Set<String> SELF_CLOSING = Set.of("img", "br", "hr", "area", "base", "basefont", "input", "link", "meta", "col");
    /** sanitize-html's attributes that are dropped when empty (only those that can reach the output matter). */
    private static final Set<String> NON_BOOLEAN = Set.of("href", "rel", "target", "src", "title", "style", "colspan", "rowspan");
    private static final Set<String> URL_ATTRIBUTES = Set.of("href", "src", "cite", "action", "formaction", "data", "xlink:href", "poster",
            "background", "ping", "longdesc", "usemap", "codebase", "classid", "archive", "profile", "manifest", "itemid", "dynsrc", "lowsrc");
    private static final List<String> ALLOWED_SCHEMES = List.of("http", "https", "mailto", "tel");
    private static final Map<String, List<String>> SCHEMES_BY_TAG = Map.of("iframe", List.of("https"), "video", List.of("https", "http"));
    private static final Set<String> YOUTUBE_HOSTS = Set.of("www.youtube.com", "youtube.com", "www.youtube-nocookie.com");
    private static final Set<String> STYLE_PROPERTIES = Set.of("color", "background-color");
    private static final List<Pattern> COLOR = List.of(
            Pattern.compile("^#[0-9a-f]{3,8}\\z", Pattern.CASE_INSENSITIVE),
            Pattern.compile("^rgba?\\([" + JS_SPACE + "]*\\d{1,3}[" + JS_SPACE + "]*,[" + JS_SPACE + "]*\\d{1,3}[" + JS_SPACE + "]*,[" + JS_SPACE
                    + "]*\\d{1,3}[" + JS_SPACE + "]*(,[" + JS_SPACE + "]*(0|1|0?\\.\\d+)[" + JS_SPACE + "]*)?\\)\\z", Pattern.CASE_INSENSITIVE));

    private static final Pattern SCHEME = Pattern.compile("^([a-zA-Z][a-zA-Z0-9.\\-+]*):");
    private static final Pattern PROTOCOL_RELATIVE = Pattern.compile("^[/\\\\]{2}");
    private static final Pattern SLASHES_AFTER_SCHEME = Pattern.compile("^(\\w+:)?[" + JS_SPACE + "]*[\\\\/][" + JS_SPACE + "]*[\\\\/]");
    private static final Pattern URL_SCHEME = Pattern.compile("^([a-zA-Z][a-zA-Z0-9+.\\-]*):");

    private static final Pattern BLOCK_END = Pattern.compile("<(br|/p|/li|/h[23]|/blockquote|/td|/th)[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern TAG = Pattern.compile("<[^>]+>");
    private static final Pattern ENTITY = Pattern.compile("&(#x[0-9a-f]+|#\\d+|\\w+);", Pattern.CASE_INSENSITIVE);
    private static final Map<String, String> ENTITIES = Map.of("amp", "&", "lt", "<", "gt", ">", "quot", "\"", "apos", "'", "nbsp", " ");
    private static final Pattern HEADING = Pattern.compile("<h([23])[^>]*>([\\s\\S]*?)</h\\1>", Pattern.CASE_INSENSITIVE);

    private static final String NOT_LINE_END = "[^\\n\\r\\u2028\\u2029]";
    private static final Pattern YOUTUBE_ID = Pattern.compile(
            "(?:youtube\\.com/(?:watch\\?(?:" + NOT_LINE_END + "*&)?v=|embed/|shorts/)|youtu\\.be/)([\\w-]{11})");
    private static final Pattern VIDEO_FILE_URL = Pattern.compile("(https?://[^" + JS_SPACE + "]+|/api/v1/media/[\\w.-]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern MP4 = Pattern.compile("\\.mp4(\\?|#|\\z)", Pattern.CASE_INSENSITIVE);

    /* ------------------------------------------------------------------ sanitiser */

    @Override
    public String sanitizeBody(String html) {
        if (html == null || jsTrim(html).isEmpty()) return "";
        // As sanitize-html does: a CDATA section outside SVG / MathML is a bogus comment ending at the first ">".
        String input = html.replace("<![CDATA[", "<!&#91;CDATA[");
        Document shell = Document.createShell("");
        List<Node> nodes = Parser.htmlParser().setTrackPosition(true).parseFragmentInput(input, shell.body(), "");
        StringBuilder out = new StringBuilder(input.length());
        for (Node node : nodes) write(node, out);
        return jsTrim(out.toString());
    }

    private void write(Node node, StringBuilder out) {
        if (node instanceof CDataNode) return;
        if (node instanceof TextNode text) {
            out.append(escape(text.getWholeText(), false));
            return;
        }
        if (node instanceof DataNode data) {
            // Raw text (e.g. an iframe's fallback): escaped as text, never re-parsed.
            out.append(escape(data.getWholeData(), false));
            return;
        }
        if (!(node instanceof Element element)) return; // comments, doctype, processing instructions
        String name = element.normalName();
        if (element.sourceRange().isImplicit() && !isStrayParagraphEnd(element, name)) {
            // Added by the HTML5 tree builder, not in the markup: only its content.
            writeChildren(element, out);
            return;
        }
        if (NON_TEXT_TAGS.contains(name)) return;

        List<String[]> attributes = new ArrayList<>();
        switch (name) {
            case "a" -> {
                attributes.add(new String[] {"href", element.hasAttr("href") ? element.attr("href") : null});
                if (element.hasAttr("target") && "_blank".equals(element.attr("target"))) {
                    attributes.add(new String[] {"target", "_blank"});
                    attributes.add(new String[] {"rel", "noopener noreferrer"});
                }
            }
            case "video" -> {
                attributes.add(new String[] {"src", element.hasAttr("src") ? element.attr("src") : null});
                attributes.add(new String[] {"controls", ""});
            }
            default -> {
                for (Attribute attribute : element.attributes()) attributes.add(new String[] {attribute.getKey(), attribute.getValue()});
                name = RENAMED.getOrDefault(name, name);
            }
        }
        if (!ALLOWED_TAGS.contains(name)) {
            // Disallowed tag: dropped, its content kept.
            writeChildren(element, out);
            return;
        }

        int start = out.length();
        String videoSrc = null;
        out.append('<').append(name);
        List<String> allowed = ALLOWED_ATTRIBUTES.getOrDefault(name, List.of());
        for (String[] attribute : attributes) {
            String key = attribute[0];
            String value = attribute[1];
            if ("".equals(value) && NON_BOOLEAN.contains(key)) continue;
            if (!allowed.contains(key)) continue;
            if (URL_ATTRIBUTES.contains(key) && naughtyHref(name, value)) continue;
            if ("iframe".equals(name) && "src".equals(key) && !isYoutubeFrame(value)) continue;
            if ("style".equals(key)) {
                value = filterStyle(value);
                if (value == null || value.isEmpty()) continue;
            }
            if ("video".equals(name) && "src".equals(key)) videoSrc = value;
            out.append(' ').append(key);
            if (value != null && !value.isEmpty()) out.append("=\"").append(escape(value, true)).append('"');
        }
        if (SELF_CLOSING.contains(name)) {
            out.append(" />");
        } else {
            out.append('>');
            writeChildren(element, out);
            out.append("</").append(name).append('>');
        }
        // Video files: only absolute http(s) URLs or files of the media library; otherwise the whole element goes.
        if ("video".equals(name) && !isVideoFileUrl(videoSrc)) out.setLength(start);
    }

    private void writeChildren(Element element, StringBuilder out) {
        for (Node child : element.childNodes()) write(child, out);
    }

    /** A stray {@code </p>} becomes an empty paragraph in both parsers. */
    private static boolean isStrayParagraphEnd(Element element, String name) {
        return "p".equals(name) && element.childNodeSize() == 0 && !element.endSourceRange().isImplicit();
    }

    private static String escape(String value, boolean quote) {
        StringBuilder out = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append(quote ? "&quot;" : "\"");
                default -> out.append(c);
            }
        }
        return out.toString();
    }

    /** True when {@code href} uses a scheme the tag does not allow, or is protocol-relative. */
    private static boolean naughtyHref(String tag, String href) {
        if (href == null) return false;
        String clean = cleanHref(href);
        Matcher scheme = SCHEME.matcher(clean);
        if (!scheme.find()) return PROTOCOL_RELATIVE.matcher(clean).find();
        return !SCHEMES_BY_TAG.getOrDefault(tag, ALLOWED_SCHEMES).contains(scheme.group(1).toLowerCase(Locale.ROOT));
    }

    /** Removes what browsers ignore inside URLs: control characters, spaces and embedded comments. */
    private static String cleanHref(String href) {
        StringBuilder out = new StringBuilder(href.length());
        for (int i = 0; i < href.length(); i++) {
            char c = href.charAt(i);
            if (c > 0x20) out.append(c);
        }
        String value = out.toString();
        while (true) {
            int first = value.indexOf("<!--");
            if (first == -1) break;
            int last = value.indexOf("-->", first + 4);
            if (last == -1) break;
            value = value.substring(0, first) + value.substring(last + 3);
        }
        return value;
    }

    /** iframe src: an absolute URL on one of YouTube's hosts (relative URLs are refused). */
    private static boolean isYoutubeFrame(String src) {
        if (src == null) return false;
        String value = SLASHES_AFTER_SCHEME.matcher(src).replaceFirst("$1//");
        if (value.startsWith("relative:")) return false;
        String host = hostOf(value);
        return host != null && YOUTUBE_HOSTS.contains(host);
    }

    /**
     * The host of an absolute URL, read like the WHATWG URL parser does for special schemes
     * (http, https…); null for a relative or invalid URL.
     */
    private static String hostOf(String url) {
        int from = 0;
        int to = url.length();
        while (from < to && url.charAt(from) <= 0x20) from++;
        while (to > from && url.charAt(to - 1) <= 0x20) to--;
        String value = url.substring(from, to).replace("\t", "").replace("\n", "").replace("\r", "");
        Matcher scheme = URL_SCHEME.matcher(value);
        if (!scheme.find()) return null;
        String name = scheme.group(1).toLowerCase(Locale.ROOT);
        if (!Set.of("http", "https", "ftp", "ws", "wss").contains(name)) return null;
        int i = scheme.end();
        while (i < value.length() && (value.charAt(i) == '/' || value.charAt(i) == '\\')) i++;
        int end = i;
        while (end < value.length() && "/\\?#".indexOf(value.charAt(end)) < 0) end++;
        String authority = value.substring(i, end);
        int at = authority.lastIndexOf('@');
        if (at >= 0) authority = authority.substring(at + 1);
        if (authority.startsWith("[")) return null;
        int colon = authority.lastIndexOf(':');
        String host = colon >= 0 ? authority.substring(0, colon) : authority;
        if (colon >= 0 && !authority.substring(colon + 1).chars().allMatch(Character::isDigit)) return null;
        if (host.isEmpty()) return null;
        for (int k = 0; k < host.length(); k++) {
            char c = host.charAt(k);
            if (c <= 0x20 || "#%/:<>?@[\\]^|".indexOf(c) >= 0) return null;
        }
        return host.toLowerCase(Locale.ROOT);
    }

    /**
     * span style: only {@code color} / {@code background-color} with a hex or rgb(a) value, written
     * as {@code prop:value} joined by ";". Null when the declarations cannot be parsed (the whole
     * attribute is then dropped, as a CSS parse error does in sanitize-html).
     */
    private static String filterStyle(String style) {
        List<String> declarations = splitDeclarations(style);
        if (declarations == null) return null;
        List<String> kept = new ArrayList<>();
        for (String declaration : declarations) {
            String withoutComments = stripComments(declaration, true);
            if (withoutComments.isBlank()) continue;
            int colon = colonOf(declaration);
            if (colon < 0) return null; // "Unknown word"
            String property = stripComments(declaration.substring(0, colon), true).trim();
            String value = cssTrim(stripComments(declaration.substring(colon + 1), false));
            boolean important = false;
            Matcher bang = Pattern.compile("![ \\t\\n\\r\\f]*important$", Pattern.CASE_INSENSITIVE).matcher(value);
            if (bang.find()) {
                important = true;
                value = cssTrim(value.substring(0, bang.start()));
            }
            if (!STYLE_PROPERTIES.contains(property)) continue;
            String colour = value;
            if (COLOR.stream().noneMatch(pattern -> pattern.matcher(colour).find())) continue;
            kept.add(property + ":" + value + (important ? " !important" : ""));
        }
        return String.join(";", kept);
    }

    /** Declarations split at top-level ";"; null on unbalanced brackets, quotes or comments, or on braces. */
    private static List<String> splitDeclarations(String style) {
        List<String> out = new ArrayList<>();
        int depth = 0;
        char quote = 0;
        int start = 0;
        for (int i = 0; i < style.length(); i++) {
            char c = style.charAt(i);
            if (quote != 0) {
                if (c == '\\') i++;
                else if (c == quote) quote = 0;
                continue;
            }
            if (c == '/' && i + 1 < style.length() && style.charAt(i + 1) == '*') {
                int close = style.indexOf("*/", i + 2);
                if (close < 0) return null;
                i = close + 1;
                continue;
            }
            switch (c) {
                case '"', '\'' -> quote = c;
                case '(' -> depth++;
                case ')' -> depth--;
                case '{', '}' -> {
                    return null;
                }
                case ';' -> {
                    if (depth == 0) {
                        out.add(style.substring(start, i));
                        start = i + 1;
                    }
                }
                default -> {
                }
            }
            if (depth < 0) return null;
        }
        if (quote != 0 || depth != 0) return null;
        out.add(style.substring(start));
        return out;
    }

    private static int colonOf(String declaration) {
        int depth = 0;
        for (int i = 0; i < declaration.length(); i++) {
            char c = declaration.charAt(i);
            if (c == '/' && i + 1 < declaration.length() && declaration.charAt(i + 1) == '*') {
                i = declaration.indexOf("*/", i + 2) + 1;
                continue;
            }
            if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == ':' && depth == 0) return i;
        }
        return -1;
    }

    /**
     * Comments of a declaration part. postcss keeps a comment inside a value only when it sits
     * between two words; {@code all} removes every comment.
     */
    private static String stripComments(String text, boolean all) {
        StringBuilder out = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            int open = text.indexOf("/*", i);
            if (open < 0) {
                out.append(text, i, text.length());
                break;
            }
            int close = text.indexOf("*/", open + 2);
            if (close < 0) close = text.length() - 2;
            out.append(text, i, open);
            String comment = text.substring(open, Math.min(text.length(), close + 2));
            boolean spaceBefore = out.isEmpty() || isCssSpace(out.charAt(out.length() - 1));
            int after = close + 2;
            boolean spaceAfter = after >= text.length() || isCssSpace(text.charAt(after));
            if (!all && !spaceBefore && !spaceAfter) out.append(comment);
            i = after;
        }
        return out.toString();
    }

    private static boolean isCssSpace(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\f';
    }

    private static String cssTrim(String value) {
        int from = 0;
        int to = value.length();
        while (from < to && isCssSpace(value.charAt(from))) from++;
        while (to > from && isCssSpace(value.charAt(to - 1))) to--;
        return value.substring(from, to);
    }

    /* ------------------------------------------------------------------ text, words, outline */

    @Override
    public String toText(String html) {
        if (html == null) return "";
        String value = BLOCK_END.matcher(html).replaceAll(" ");
        value = TAG.matcher(value).replaceAll("");
        value = ENTITY.matcher(value).replaceAll(match -> Matcher.quoteReplacement(decodeEntity(match.group(0), match.group(1))));
        value = SPACES.matcher(value).replaceAll(" ");
        return jsTrim(value);
    }

    private static String decodeEntity(String match, String code) {
        if (code.charAt(0) == '#') {
            boolean hex = Character.toLowerCase(code.charAt(1)) == 'x';
            BigInteger value = new BigInteger(hex ? code.substring(2) : code.substring(1), hex ? 16 : 10);
            if (value.compareTo(BigInteger.valueOf(Character.MAX_CODE_POINT)) > 0) return match;
            return new String(Character.toChars(value.intValue()));
        }
        return ENTITIES.getOrDefault(code.toLowerCase(Locale.ROOT), match);
    }

    @Override
    public int countWords(String html) {
        String words = toText(html);
        if (words.isEmpty()) return 0;
        int count = 1;
        for (int i = 0; i < words.length(); i++) if (words.charAt(i) == ' ') count++;
        return count;
    }

    @Override
    public int readingMinutes(String html) {
        return (int) Math.max(1, Math.round(countWords(html) / 200.0));
    }

    @Override
    public List<OutlineItem> outline(String html) {
        List<OutlineItem> outline = new ArrayList<>();
        if (html == null) return outline;
        int h2 = 0;
        int h3 = 0;
        Matcher matcher = HEADING.matcher(html);
        while (matcher.find()) {
            int level = Integer.parseInt(matcher.group(1));
            String text = toText(matcher.group(2));
            if (text.isEmpty()) continue;
            if (level == 2) {
                h2++;
                h3 = 0;
            } else {
                h3++;
            }
            String major = String.format("%02d", h2);
            outline.add(new OutlineItem(level, text, level == 2 ? major : major + "." + h3));
        }
        return outline;
    }

    /* ------------------------------------------------------------------ cover video */

    @Override
    public String youtubeIdOf(String url) {
        if (url == null) return null;
        Matcher matcher = YOUTUBE_ID.matcher(url);
        return matcher.find() ? matcher.group(1) : null;
    }

    @Override
    public boolean isVideoFileUrl(String url) {
        String value = url == null ? "" : url;
        return VIDEO_FILE_URL.matcher(value).matches() && MP4.matcher(value).find();
    }

    @Override
    public boolean isCoverVideoUrl(String url) {
        return youtubeIdOf(url) != null || isVideoFileUrl(url);
    }

    /** {@code String.prototype.trim}. */
    static String jsTrim(String value) {
        int from = 0;
        int to = value.length();
        while (from < to && isJsSpace(value.charAt(from))) from++;
        while (to > from && isJsSpace(value.charAt(to - 1))) to--;
        return value.substring(from, to);
    }

    private static boolean isJsSpace(char c) {
        return c == '\t' || c == '\n' || c == '\u000B' || c == '\f' || c == '\r' || c == ' ' || c == ' ' || c == ' '
                || (c >= ' ' && c <= ' ') || c == ' ' || c == ' ' || c == ' ' || c == ' ' || c == '　'
                || c == '﻿';
    }
}
