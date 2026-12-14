package vn.timpte.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The shared layer: ApiResponse envelope, ErrorCode answers, JWT login and the access rules of
 * SecurityConfig, and the json-server compatible content API.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CoreApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    private String login() throws Exception {
        String body = mvc.perform(post("/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@timpte.vn\",\"password\":\"Tim@2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.data.accessToken");
    }

    @Test
    void loginIssuesJwtAndMeReadsIt() throws Exception {
        String token = login();
        mvc.perform(get("/v1/admin/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("admin@timpte.vn"))
                .andExpect(jsonPath("$.timestamp").isString());
    }

    @Test
    void wrongPasswordIsInvalidCredentials() throws Exception {
        mvc.perform(post("/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@timpte.vn\",\"password\":\"sai-mat-khau\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.details").isArray());
    }

    @Test
    void adminApiNeedsAValidToken() throws Exception {
        mvc.perform(get("/v1/admin/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/v1/admin/dashboard").header("Authorization", "Bearer khong-phai-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void lookupsAndDashboardForAdmin() throws Exception {
        String token = login();
        mvc.perform(get("/v1/admin/lookups").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enums.LeadStatus").isArray())
                .andExpect(jsonPath("$.data.courses").isArray())
                .andExpect(jsonPath("$.data.persistent").value(false));
        mvc.perform(get("/v1/admin/badges").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isMap());
    }

    @Test
    void publicContentIsEnvelopedAndPrivateDataHidden() throws Exception {
        mvc.perform(get("/homePage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isMap());
        mvc.perform(get("/faqs").param("topic", "placement-test"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].topic").value("placement-test"));
        mvc.perform(get("/rubricCriteria"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void contentWritesNeedAdminButAnalyticsIsOpen() throws Exception {
        mvc.perform(delete("/faqs/1")).andExpect(status().isUnauthorized());
        mvc.perform(post("/analyticsEvents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"VISIT\",\"page\":\"placement-test\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("VISIT"));
    }

    @Test
    void unknownPathAndExpiredUndoUseErrorCodes() throws Exception {
        mvc.perform(get("/v1/khong-ton-tai"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        String token = login();
        mvc.perform(post("/v1/admin/undo").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"undoToken\":\"het-han\"}"))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.code").value("UNDO_EXPIRED"));
    }
}
