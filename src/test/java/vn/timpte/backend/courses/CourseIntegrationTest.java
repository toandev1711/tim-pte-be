package vn.timpte.backend.courses;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

/** Courses: admin list, validation, create / update / visibility / undo / delete rules, public reads. */
@SpringBootTest(properties = "app.storage.dir=target/test-storage")
@AutoConfigureMockMvc
class CourseIntegrationTest {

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
    void listsSeedCoursesWithGroupCounts() throws Exception {
        mvc.perform(get("/v1/admin/courses").header("Authorization", token).param("pageSize", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].id").value("pte-beginner"))
                .andExpect(jsonPath("$.data[0].usage.caseStudies").value(0))
                .andExpect(jsonPath("$.meta.pageSize").value(3))
                .andExpect(jsonPath("$.meta.groupCounts.IELTS").value(0));
        mvc.perform(get("/v1/admin/courses")).andExpect(status().isUnauthorized());
    }

    @Test
    void createRejectsMissingNameAndFaqWithoutAnswer() throws Exception {
        mvc.perform(post("/v1/admin/courses").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  \",\"faqs\":[{\"question\":\"Học bao lâu?\"}]}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("Vui lòng nhập tên khóa học"))
                .andExpect(jsonPath("$.details[0].field").value("name"))
                .andExpect(jsonPath("$.details[1].field").value("faqs[0].answer"))
                .andExpect(jsonPath("$.details[1].message").value("Câu hỏi “Học bao lâu?” chưa có câu trả lời"));
        mvc.perform(post("/v1/admin/courses").header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("[1]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void createUpdateHideUndoAndDelete() throws Exception {
        String created = mvc.perform(post("/v1/admin/courses").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Khóa Kiểm Thử Tích Hợp","tags":"A, B,,C","tuitionFee":"2.000.000đ","durationMode":"MATRIX",
                                 "durationTargets":[{"id":"T 1","label":"Mục tiêu 1"},{"label":""}],
                                 "durationMatrix":{"t-1":{"ZERO":"4 tuần"}},"outcomes":"Một\\nHai"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.slug").value("khoa-kiem-thu-tich-hop"))
                .andExpect(jsonPath("$.data.tags.length()").value(3))
                .andExpect(jsonPath("$.data.tuitionFee").value(2000000))
                .andExpect(jsonPath("$.data.durationTargets[0].id").value("t-1"))
                .andExpect(jsonPath("$.data.durationMatrix.t-1.ZERO").value("4 tuần"))
                .andExpect(jsonPath("$.data.durationMatrix.t-1.BASIC").isEmpty())
                .andExpect(jsonPath("$.data.outcomes[1]").value("Hai"))
                .andExpect(jsonPath("$.data.usage.featuredStudents").value(0))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.data.id");

        mvc.perform(put("/v1/admin/courses/" + id).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Tên mới\",\"courseGroup\":\"IELTS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slug").value("khoa-kiem-thu-tich-hop"))
                .andExpect(jsonPath("$.data.programLine").isEmpty());

        mvc.perform(get("/v1/public/courses/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.data.tuitionFee").doesNotExist());
        mvc.perform(patch("/v1/admin/courses/" + id + "/visibility").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isHidden\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isHidden").value(true));
        mvc.perform(get("/v1/public/courses/" + id)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("COURSE_NOT_FOUND"));

        String bulk = mvc.perform(post("/v1/admin/courses/bulk-visibility").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[\"" + id + "\",\"nope\"],\"isHidden\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.affectedIds[0]").value(id))
                .andExpect(jsonPath("$.data.skippedIds[0]").value("nope"))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(post("/v1/admin/undo").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"undoToken\":\"" + JsonPath.read(bulk, "$.data.undoToken") + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.restoredIds[0]").value(id));
        mvc.perform(get("/v1/admin/courses/" + id).header("Authorization", token)).andExpect(jsonPath("$.data.isHidden").value(true));
        mvc.perform(get("/v1/public/courses").param("courseGroup", "IELTS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.data[*].id", not(hasItem(id))));

        mvc.perform(delete("/v1/admin/courses/pte-advanced-65").header("Authorization", token))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COURSE_IN_USE"))
                .andExpect(jsonPath("$.message").value("Khóa học đang được dùng bởi 5 câu chuyện học viên. Hãy gỡ liên kết trước khi xóa."));
        mvc.perform(delete("/v1/admin/courses/" + id).header("Authorization", token)).andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id));
        mvc.perform(get("/v1/admin/courses/" + id).header("Authorization", token)).andExpect(status().isNotFound());

        byte[] csv = mvc.perform(post("/v1/admin/courses/export").header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(csv, java.nio.charset.StandardCharsets.UTF_8)).startsWith("﻿\"Khóa học\",\"Nhóm\"");
    }

    @Test
    void lookupsListLiveCourses() throws Exception {
        mvc.perform(get("/v1/admin/lookups").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.courses[0].id").value("pte-beginner"))
                .andExpect(jsonPath("$.data.courses[0].isHidden").value(false))
                .andExpect(jsonPath("$.data.courses[0].tuitionFee").doesNotExist());
    }
}
