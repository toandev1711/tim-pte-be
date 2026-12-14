package vn.timpte.backend.media;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Media end to end: upload checks (OQ-10), a stored upload, and the public file with byte ranges. */
@SpringBootTest(properties = "app.storage.dir=target/test-storage/media")
@AutoConfigureMockMvc
class MediaIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper mapper;

    private String auth;

    @BeforeEach
    void login() throws Exception {
        String body = mvc.perform(post("/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@timpte.vn\",\"password\":\"Tim@2026\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        auth = "Bearer " + mapper.readTree(body).at("/data/accessToken").asString();
    }

    @Test
    void uploadIsCheckedLikeTheOriginalApi() throws Exception {
        mvc.perform(multipart("/v1/admin/media").file(new MockMultipartFile("file", "a.png", "image/png", new byte[] {1})))
                .andExpect(status().isUnauthorized());

        // No `file` part.
        mvc.perform(multipart("/v1/admin/media").param("width", "10").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("Chưa chọn tệp."))
                .andExpect(jsonPath("$.details[0].field").value("file"))
                .andExpect(jsonPath("$.details[0].code").value("REQUIRED"));

        mvc.perform(multipart("/v1/admin/media").header(HttpHeaders.AUTHORIZATION, auth)
                        .file(new MockMultipartFile("file", "a.gif", "image/gif", new byte[] {1})))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_FILE_TYPE"));

        byte[] sixMb = new byte[6 * 1024 * 1024];
        mvc.perform(multipart("/v1/admin/media").header(HttpHeaders.AUTHORIZATION, auth)
                        .file(new MockMultipartFile("file", "long.mp3", "audio/mpeg", sixMb)))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"))
                .andExpect(jsonPath("$.message").value("Tệp vượt quá 5 MB."));
    }

    @Test
    void uploadedFileIsStoredAndServedWithRanges() throws Exception {
        byte[] bytes = new byte[100];
        Arrays.fill(bytes, (byte) 7);
        bytes[10] = 42;
        JsonNode uploaded = mapper.readTree(mvc.perform(multipart("/v1/admin/media").header(HttpHeaders.AUTHORIZATION, auth)
                        .file(new MockMultipartFile("file", "Ảnh bìa.PNG", "IMAGE/PNG", bytes))
                        .param("width", "1200").param("height", "0x276"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fileName").value("Ảnh bìa.PNG"))
                .andExpect(jsonPath("$.data.mimeType").value("image/png"))
                .andExpect(jsonPath("$.data.mediaType").value("IMAGE"))
                .andExpect(jsonPath("$.data.sizeBytes").value(100))
                .andExpect(jsonPath("$.data.width").value(1200))
                .andExpect(jsonPath("$.data.height").value(630))
                .andExpect(jsonPath("$.data.uploadedBy").value("u-admin"))
                .andExpect(jsonPath("$.data.url", matchesPattern("/api/v1/media/[0-9a-f-]{36}\\.png")))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        String file = uploaded.at("/data/url").asString().substring("/api".length());

        mvc.perform(get(file))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "image/png"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "public, max-age=31536000, immutable"))
                .andExpect(content().bytes(bytes));
        mvc.perform(get(file).header(HttpHeaders.RANGE, "bytes=10-12"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 10-12/100"))
                .andExpect(content().bytes(new byte[] {42, 7, 7}));
        mvc.perform(get(file).header(HttpHeaders.RANGE, "bytes=100-"))
                .andExpect(status().isRequestedRangeNotSatisfiable())
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes */100"))
                .andExpect(content().bytes(new byte[0]));

        mvc.perform(get("/v1/media/missing.png"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEDIA_NOT_FOUND"));
    }
}
