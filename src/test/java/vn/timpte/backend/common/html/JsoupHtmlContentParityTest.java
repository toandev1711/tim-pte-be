package vn.timpte.backend.common.html;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Replays html-parity.json, produced from the original html.js (sanitize-html 2.18) by
 * tests/html-parity.mjs: the Java helpers must give the same output for every case.
 */
class JsoupHtmlContentParityTest {

    private final HtmlContent html = new JsoupHtmlContent();
    private final JsonMapper mapper = JsonMapper.builder().build();

    private JsonNode fixture() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/html-parity.json")) {
            return mapper.readTree(in);
        }
    }

    @Test
    void sanitizeBodyMatchesTheOriginal() throws IOException {
        List<String> mismatches = new ArrayList<>();
        JsonNode cases = fixture().get("sanitize");
        for (JsonNode item : cases) {
            String got = html.sanitizeBody(item.get("input").asString());
            if (!got.equals(item.get("output").asString())) mismatches.add(item.get("input").asString() + "\n  js  : " + item.get("output").asString() + "\n  java: " + got);
        }
        assertThat(cases.size()).isGreaterThan(100);
        assertThat(mismatches).isEmpty();
    }

    @Test
    void textOutlineAndReadingTimeMatchTheOriginal() throws IOException {
        List<String> mismatches = new ArrayList<>();
        for (JsonNode item : fixture().get("text")) {
            String input = item.get("input").asString();
            JsonNode outline = mapper.valueToTree(html.outline(input));
            boolean same = html.toText(input).equals(item.get("text").asString())
                    && html.countWords(input) == item.get("words").asInt()
                    && html.readingMinutes(input) == item.get("minutes").asInt()
                    && outline.equals(item.get("outline"));
            if (!same) mismatches.add(input);
        }
        assertThat(mismatches).isEmpty();
    }

    @Test
    void videoUrlsMatchTheOriginal() throws IOException {
        for (JsonNode item : fixture().get("urls")) {
            String input = item.get("input").asString();
            JsonNode youtubeId = item.get("youtubeId");
            assertThat(html.youtubeIdOf(input)).as(input).isEqualTo(youtubeId.isNull() ? null : youtubeId.asString());
            assertThat(html.isVideoFileUrl(input)).as(input).isEqualTo(item.get("videoFile").asBoolean());
            assertThat(html.isCoverVideoUrl(input)).as(input).isEqualTo(item.get("coverVideo").asBoolean());
        }
    }

    @Test
    void scriptsHandlersAndUnsafeLinksAreRemoved() {
        assertThat(html.sanitizeBody("<p onclick=\"x()\">Hi<script>alert(1)</script> <a href=\"javascript:alert(1)\">x</a></p>"))
                .isEqualTo("<p>Hi <a>x</a></p>");
        assertThat(html.sanitizeBody("<iframe src=\"https://evil.example/embed\"></iframe><iframe src=\"https://www.youtube.com/embed/abc\"></iframe>"))
                .isEqualTo("<iframe></iframe><iframe src=\"https://www.youtube.com/embed/abc\"></iframe>");
    }
}
