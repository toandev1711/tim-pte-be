package vn.timpte.backend.testattempts;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockPart;
import org.springframework.test.web.servlet.MockMvc;

/** The placement test from the learner's first form to the published report, and the admin grading in between. */
@SpringBootTest(properties = "app.storage.dir=target/test-storage")
@AutoConfigureMockMvc
class TestAttemptApiTest {

    private static final String TOKEN = "X-Attempt-Token";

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
    void listsAttemptsWithGradingCounts() throws Exception {
        mvc.perform(get("/v1/admin/test-attempts").param("gradingStatus", "REPORT_SENT").param("sort", "fullName:asc")
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].gradingStatus").value("REPORT_SENT"))
                .andExpect(jsonPath("$.meta.gradingStatusCounts.ALL").isNumber())
                .andExpect(jsonPath("$.meta.page").value(1));

        mvc.perform(get("/v1/admin/test-attempts/nope").header("Authorization", bearer))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEST_ATTEMPT_NOT_FOUND"));

        mvc.perform(post("/v1/admin/test-attempts/export").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[\"ta-01\"]}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("kiem-tra-dau-vao.csv")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Trần Minh Khang")));
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        mvc.perform(post("/v1/public/test-attempts").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details[*].field").value(hasItem("fullName")))
                .andExpect(jsonPath("$.details[*].field").value(hasItem("phoneNumber")));

        mvc.perform(post("/v1/public/test-attempts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"An\",\"phoneNumber\":\"0912345678\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("CONSENT_REQUIRED"));

        mvc.perform(put("/v1/admin/test-attempts/ta-01/evaluation").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"overallLevel\":7}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.details[0].field").value("overallLevel"))
                .andExpect(jsonPath("$.details[0].code").value("OUT_OF_RANGE"));

        mvc.perform(post("/v1/admin/test-attempts/bulk-delete").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[]}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Chưa chọn mục nào."));
    }

    @Test
    void runsThePublicFlowFromCreateToReport() throws Exception {
        String created = mvc.perform(post("/v1/public/test-attempts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\" Nguyễn Văn Test \",\"phoneNumber\":\"0912 345 678\",\"hasConsent\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.attemptCode").value(matchesPattern("KT\\d{6}")))
                .andExpect(jsonPath("$.data.attemptAccessToken").value(matchesPattern("[A-Za-z0-9_-]{32}")))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.data.id");
        String token = JsonPath.read(created, "$.data.attemptAccessToken");
        String code = JsonPath.read(created, "$.data.attemptCode");
        String base = "/v1/public/test-attempts/" + id;

        mvc.perform(get(base + "/questions").header(TOKEN, "wrong")).andExpect(status().isNotFound());
        mvc.perform(patch(base).header(TOKEN, token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"testType\":\"PTE_24_42\",\"deviceCheckedAt\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.testType").value("PTE_24_42"));
        mvc.perform(get(base + "/questions").header(TOKEN, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.data[*].id").value(hasItem("RA1024")));

        byte[] recording = new byte[2048];
        Arrays.fill(recording, (byte) 7);
        mvc.perform(multipart(HttpMethod.PUT, base + "/answers/RA1024").header(TOKEN, token)
                        .part(new MockPart("audio", "recording.webm", recording, MediaType.parseMediaType("audio/webm")))
                        .part(new MockPart("recordingAttempt", "1".getBytes())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.hasAudio").value(true));
        mvc.perform(put(base + "/answers/WFD2a").header(TOKEN, token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"textAnswer\":\"the library is open\",\"listenCount\":4}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("LISTEN_LIMIT_EXCEEDED"));
        mvc.perform(put(base + "/answers/WFD2a").header(TOKEN, token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"textAnswer\":\"the library is open\",\"listenCount\":1}"))
                .andExpect(status().isOk());
        mvc.perform(post(base + "/submit").header(TOKEN, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"));

        // Admin grading
        mvc.perform(get("/v1/admin/test-attempts").param("keyword", code).header("Authorization", bearer))
                .andExpect(jsonPath("$.data[0].id").value(id))
                .andExpect(jsonPath("$.data[0].gradingStatus").value("NOT_GRADED"));
        mvc.perform(get("/v1/admin/test-attempts/" + id + "/recordings/RA1024").header("Authorization", bearer)
                        .header("Range", "bytes=0-9"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string("Content-Range", "bytes 0-9/2048"));

        String recommended = mvc.perform(get("/v1/admin/test-attempts/" + id + "/recommendations").param("overallLevel", "2")
                        .header("Authorization", bearer))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String courseKey = JsonPath.read(recommended, "$.data.courses[0].courseKey");
        Object groupText = JsonPath.read(recommended, "$.data.courses[0].groupDurationText");
        String classMode = groupText != null ? "GROUP" : "ONE_ON_ONE";

        mvc.perform(post("/v1/admin/test-attempts/" + id + "/report").header("Authorization", bearer))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("EVALUATION_INCOMPLETE"));
        mvc.perform(put("/v1/admin/test-attempts/" + id + "/evaluation").header("Authorization", bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"skillLevels\":{\"speaking\":2,\"listening\":3},\"overallLevel\":2,\"quotedTuitionFee\":\"8.500.000\","
                                + "\"recommendedCourses\":[{\"courseKey\":\"" + courseKey + "\",\"classMode\":\"" + classMode + "\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quotedTuitionFee").value(8500000))
                .andExpect(jsonPath("$.data.gradingStatus").value("GRADING"));
        String report = mvc.perform(post("/v1/admin/test-attempts/" + id + "/report").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String reportToken = JsonPath.read(report, "$.data.reportToken");

        mvc.perform(get("/v1/public/test-reports/" + reportToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attemptCode").value(code))
                .andExpect(jsonPath("$.data.overallLevel").value(2));
        mvc.perform(get("/v1/public/test-reports/" + reportToken + "/answers").param("skill", "speaking"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.answers[0].questionId").value("RA1024"));
        mvc.perform(post("/v1/admin/test-attempts/" + id + "/mark-sent").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gradingStatus").value("REPORT_SENT"));
    }
}
