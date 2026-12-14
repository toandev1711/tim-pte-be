package vn.timpte.backend.posts;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Posts end to end: admin list, validation, a published post seen by the public site, bulk delete + undo, CSV. */
@SpringBootTest(properties = "app.storage.dir=target/test-storage/posts")
@AutoConfigureMockMvc
class PostsIntegrationTest {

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

    private JsonNode json(org.springframework.test.web.servlet.ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    @Test
    void adminListIsFilteredByCategoryAndCounted() throws Exception {
        mvc.perform(get("/v1/admin/posts").param("category", "PTE_NEWS"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/v1/admin/posts").header(HttpHeaders.AUTHORIZATION, auth)
                        .param("category", "PTE_NEWS").param("pageSize", "3").param("sort", "publishedAt:desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[*].category", everyItem(is("PTE_NEWS"))))
                .andExpect(jsonPath("$.data[0].effectiveStatus").exists())
                .andExpect(jsonPath("$.data[0].publishChecklist").isArray())
                .andExpect(jsonPath("$.meta.page").value(1))
                .andExpect(jsonPath("$.meta.pageSize").value(3))
                .andExpect(jsonPath("$.meta.statusCounts.ALL").isNumber());

        // BR: the list always belongs to one category.
        mvc.perform(get("/v1/admin/posts").header(HttpHeaders.AUTHORIZATION, auth))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[0].field").value("category"));
    }

    @Test
    void createReportsValidationErrorsLikeTheOriginalApi() throws Exception {
        mvc.perform(post("/v1/admin/posts").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"category\":\"STUDY_TIPS\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("Vui lòng nhập tiêu đề"))
                .andExpect(jsonPath("$.details[0].field").value("title"))
                .andExpect(jsonPath("$.details[0].code").value("REQUIRED"));

        mvc.perform(post("/v1/admin/posts").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"STUDY_TIPS\",\"title\":\"Sắp đăng\",\"status\":\"SCHEDULED\",\"scheduledAt\":\"2020-01-01T00:00:00Z\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("SCHEDULE_IN_PAST"))
                .andExpect(jsonPath("$.details[0].field").value("scheduledAt"));

        // A body that is not JSON is the original API's 400, not a Jackson error.
        mvc.perform(post("/v1/admin/posts").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{oops"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void publishedPostIsSanitisedShownPubliclyAndCanBeDeletedAndRestored() throws Exception {
        JsonNode created = json(mvc.perform(post("/v1/admin/posts").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"category":"STUDY_TIPS","title":"Luyện Read Aloud mỗi ngày","status":"PUBLISHED",
                                 "bodyHtml":"<h2>Mở đầu</h2><p onclick=\\"x()\\">Xin <b>chào</b><script>alert(1)</script></p>"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.slug").value("luyen-read-aloud-moi-ngay"))
                .andExpect(jsonPath("$.data.bodyHtml").value("<h2>Mở đầu</h2><p>Xin <strong>chào</strong></p>"))
                .andExpect(jsonPath("$.data.outline[0].text").value("Mở đầu"))
                .andExpect(jsonPath("$.data.outline[0].number").value("01"))
                .andExpect(jsonPath("$.data.effectiveStatus").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.authorName").value("Hương Giang")));
        String id = created.at("/data/id").asString();

        mvc.perform(get("/v1/public/posts/luyen-read-aloud-moi-ngay"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id))
                .andExpect(jsonPath("$.data.createdBy").doesNotExist());
        mvc.perform(post("/v1/public/posts/" + id + "/views"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.viewCount").value(1));

        JsonNode deleted = json(mvc.perform(post("/v1/admin/posts/bulk-delete").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[\"" + id + "\",\"p-missing\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.affectedIds[0]").value(id))
                .andExpect(jsonPath("$.data.skippedIds[0]").value("p-missing")));
        mvc.perform(get("/v1/public/posts/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_NOT_FOUND"));

        mvc.perform(post("/v1/admin/undo").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"undoToken\":\"" + deleted.at("/data/undoToken").asString() + "\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/v1/public/posts/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slug").value("luyen-read-aloud-moi-ngay"));
    }

    @Test
    void exportIsARawCsvFile() throws Exception {
        mvc.perform(post("/v1/admin/posts/export").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"filter\":{\"category\":\"PTE_NEWS\"}}"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, startsWith("attachment")))
                .andExpect(content().string(startsWith("\uFEFF\"Tiêu đề\",\"Chuyên mục\",\"Trạng thái\",\"Ngày đăng\",\"Tác giả\"\r\n")));
    }
}
