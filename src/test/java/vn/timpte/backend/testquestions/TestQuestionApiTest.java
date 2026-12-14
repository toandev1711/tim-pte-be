package vn.timpte.backend.testquestions;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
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

/** The question bank (admin CRUD, answer counts, public list) through the HTTP API. */
@SpringBootTest(properties = "app.storage.dir=target/test-storage")
@AutoConfigureMockMvc
class TestQuestionApiTest {

    @Autowired
    private MockMvc mvc;

    private String bearer;

    @BeforeEach
    void logIn() throws Exception {
        String body = mvc.perform(post("/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@timpte.vn\",\"password\":\"Tim@2026\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        bearer = "Bearer " + JsonPath.read(body, "$.data.accessToken");
    }

    @Test
    void listsTheBankWithAnswerCountsAndSectionCounts() throws Exception {
        mvc.perform(get("/v1/admin/test-questions").param("testType", "PTE_24_42").param("section", "READ_ALOUD")
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].section").value("READ_ALOUD"))
                .andExpect(jsonPath("$.data[?(@.id == 'RA1024')].isInUse").value(hasItem(true)))
                .andExpect(jsonPath("$.meta.page").value(1))
                .andExpect(jsonPath("$.meta.sectionCounts.PTE_24_42.READ_ALOUD.expected").value(1));

        mvc.perform(get("/v1/admin/test-questions")).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsAnInvalidQuestion() throws Exception {
        mvc.perform(post("/v1/admin/test-questions").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("Vui lòng chọn phần thi"))
                .andExpect(jsonPath("$.details[*].field").value(hasItem("testTypes")))
                .andExpect(jsonPath("$.details[*].field").value(hasItem("content")));

        mvc.perform(post("/v1/admin/test-questions").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"section\":\"READING\",\"testTypes\":[\"PTE_43_PLUS\"],\"content\":\"Q\",\"options\":[\"a\",\"b\"],\"correctOptionIndex\":0}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.details[0].field").value("options[2]"));

        mvc.perform(post("/v1/admin/test-questions").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{nope"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void createsAndUpdatesAQuestionShownOnThePublicList() throws Exception {
        String created = mvc.perform(post("/v1/admin/test-questions").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"section\":\"READING\",\"testTypes\":[\"PTE_43_PLUS\"],\"content\":\"  The ___ is blue. \","
                                + "\"options\":[\"sky\",\"grass\",\"sun\",\"sea\"],\"correctOptionIndex\":\"0\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value(startsWith("RD")))
                .andExpect(jsonPath("$.data.content").value("The ___ is blue."))
                .andExpect(jsonPath("$.data.isActive").value(true))
                .andExpect(jsonPath("$.data.answerCount").value(0))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.data.id");

        mvc.perform(get("/v1/public/test-questions").param("testType", "PTE_43_PLUS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.data[*].id").value(hasItem(id)));

        mvc.perform(put("/v1/admin/test-questions/" + id).header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"section\":\"READING\",\"testTypes\":[\"PTE_43_PLUS\"],\"content\":\"The ___ is green.\","
                                + "\"options\":[\"sky\",\"grass\",\"sun\",\"sea\"],\"correctOptionIndex\":1,\"isActive\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.correctOptionIndex").value(1))
                .andExpect(jsonPath("$.data.isActive").value(false));

        mvc.perform(get("/v1/public/test-questions").param("testType", "PTE_43_PLUS"))
                .andExpect(jsonPath("$.data.data[*].id").value(not(hasItem(id))));

        mvc.perform(get("/v1/admin/test-questions/nope").header("Authorization", bearer))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEST_QUESTION_NOT_FOUND"));
    }
}
