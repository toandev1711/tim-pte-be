package vn.timpte.backend.casestudies;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Case studies: admin list, validation, the draft → publish flow (BR-80 → BR-83) and the public reads. */
@SpringBootTest(properties = "app.storage.dir=target/test-storage")
@AutoConfigureMockMvc
class CaseStudyIntegrationTest {

    @Autowired
    private MockMvc mvc;

    private String token;

    @BeforeEach
    void login() throws Exception {
        String body = mvc.perform(post("/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@timpte.vn\",\"password\":\"Tim@2026\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        token = "Bearer " + JsonPath.read(body, "$.data.accessToken");
    }

    @Test
    void listsStoriesWithDisplayStatusAndCompleteness() throws Exception {
        mvc.perform(get("/v1/admin/case-studies").header("Authorization", token).param("keyword", "thao vy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value("cs-6"))
                .andExpect(jsonPath("$.data[0].displayStatus").value("PUBLISHED"))
                .andExpect(jsonPath("$.data[0].completedSectionCount").value(7))
                .andExpect(jsonPath("$.data[0].courseName").value("PTE Advanced 65+"))
                .andExpect(jsonPath("$.data[0].scoreGain").value(15))
                .andExpect(jsonPath("$.meta.statusCounts.ALL").value(1));
        mvc.perform(get("/v1/public/case-studies").param("courseId", "pte-advanced-65").param("pageSize", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].isVerified").doesNotExist())
                .andExpect(jsonPath("$.data[0].course.slug").value("pte-advanced-65"))
                .andExpect(jsonPath("$.meta.totalItems").value(5));
    }

    @Test
    void createValidatesNameHeadlineAndScores() throws Exception {
        mvc.perform(post("/v1/admin/case-studies").header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.details.length()").value(2))
                .andExpect(jsonPath("$.details[1].field").value("headline"));
        mvc.perform(post("/v1/admin/case-studies").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentName\":\"An\",\"headline\":\"H\",\"startScore\":5,\"courseId\":\"nope\",\"subScores\":{\"reading\":\"95\"}}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Điểm phải là số nguyên từ 10 đến 90"))
                .andExpect(jsonPath("$.details[1].field").value("courseId"))
                .andExpect(jsonPath("$.details[2].field").value("subScores.reading"));
    }

    @Test
    void draftPublishUnpublishAndDelete() throws Exception {
        String created = mvc.perform(post("/v1/admin/case-studies").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentName\":\"Trần Tích Hợp\",\"headline\":\"Từ 40 lên 60\",\"startScore\":\"40\",\"resultScore\":60,"
                                + "\"courseId\":\"pte-core\",\"mockScores\":\"40, 50;60 99\",\"status\":\"PUBLISHED\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.slug").value("tran-tich-hop"))
                .andExpect(jsonPath("$.data.mockScores.length()").value(3))
                .andExpect(jsonPath("$.data.scoreGain").value(20))
                .andExpect(jsonPath("$.data.scoreGap").isEmpty())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.data.id");

        mvc.perform(post("/v1/admin/case-studies/" + id + "/publish").header("Authorization", token))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CASE_STUDY_NOT_ELIGIBLE"))
                .andExpect(jsonPath("$.details[0].field").value("isVerified"));
        mvc.perform(put("/v1/admin/case-studies/" + id).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentName\":\"Trần Tích Hợp\",\"headline\":\"Từ 40 lên 60\",\"isVerified\":true,\"hasConsent\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"));
        mvc.perform(post("/v1/admin/case-studies/" + id + "/publish").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayStatus").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.publishedAt").isNotEmpty());
        mvc.perform(get("/v1/public/case-studies/tran-tich-hop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(id))
                .andExpect(jsonPath("$.data.status").doesNotExist());
        mvc.perform(put("/v1/admin/case-studies/" + id).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentName\":\"Trần Tích Hợp\",\"headline\":\"Từ 40 lên 60\",\"isVerified\":true,\"hasConsent\":true,\"status\":\"DRAFT\"}"))
                .andExpect(jsonPath("$.data.status").value("DRAFT"))
                .andExpect(jsonPath("$.data.publishedAt").isNotEmpty());
        mvc.perform(get("/v1/public/case-studies/" + id)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("CASE_STUDY_NOT_FOUND"));
        mvc.perform(delete("/v1/admin/case-studies/" + id).header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/v1/admin/case-studies/" + id).header("Authorization", token)).andExpect(status().isNotFound());
    }
}
