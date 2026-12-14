package vn.timpte.backend.leads;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import vn.timpte.backend.leads.repository.LeadStatusHistoryRepository;

/** Leads: the public form, the admin list, status changes (with history), bulk actions + undo, export, overview counters. */
@SpringBootTest(properties = "app.storage.dir=target/test-storage")
@AutoConfigureMockMvc
class LeadIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private LeadStatusHistoryRepository histories;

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
    void publicFormValidatesEveryField() throws Exception {
        mvc.perform(post("/v1/public/leads").contentType(MediaType.APPLICATION_JSON).content("{\"phoneNumber\":\"12 34\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.message").value("Vui lòng nhập họ và tên."))
                .andExpect(jsonPath("$.details.length()").value(4))
                .andExpect(jsonPath("$.details[1].code").value("INVALID_PHONE_NUMBER"))
                .andExpect(jsonPath("$.details[3].field").value("goal"));
    }

    @Test
    void listsSeedLeadsWithStatusCounts() throws Exception {
        mvc.perform(get("/v1/admin/leads").header("Authorization", token).param("keyword", "0901000201"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value("ld-02"))
                .andExpect(jsonPath("$.meta.statusCounts.ALL").value(2))
                .andExpect(jsonPath("$.meta.statusCounts.DUPLICATE").value(1));
        mvc.perform(get("/v1/admin/dashboard").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.leadStatusBreakdown.length()").value(7))
                .andExpect(jsonPath("$.data.recentLeads.length()").value(5));
        mvc.perform(get("/v1/admin/badges").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.newLeadCount").isNumber());
    }

    @Test
    void createChangeStatusBulkDeleteUndoAndExport() throws Exception {
        String created = mvc.perform(post("/v1/public/leads").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\" Nguyễn Tích Hợp \",\"phoneNumber\":\"0912 000 111\",\"programName\":\"PTE Core\","
                                + "\"programId\":\"pte-core\",\"goal\":\"PTE 60\",\"targetTimeframe\":\"OVER_6_MONTHS\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("NEW"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.data.id");

        mvc.perform(get("/v1/admin/leads").header("Authorization", token).param("keyword", "tich hop"))
                .andExpect(jsonPath("$.data[0].id").value(id))
                .andExpect(jsonPath("$.data[0].phoneNumber").value("0912000111"))
                .andExpect(jsonPath("$.data[0].programId").value("pte-core"))
                .andExpect(jsonPath("$.data[0].targetTimeframe").value("UNDECIDED"))
                .andExpect(jsonPath("$.data[0].source").value("Website"));

        mvc.perform(patch("/v1/admin/leads/" + id + "/status").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"BOGUS\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.details[0].field").value("status"));
        mvc.perform(patch("/v1/admin/leads/" + id + "/status").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"TEST_BOOKED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("TEST_BOOKED"))
                .andExpect(jsonPath("$.data.statusChangedAt").isNotEmpty());
        assertThat(histories.findByLeadIdOrderByChangedAtAsc(id)).singleElement()
                .satisfies(history -> assertThat(history.getFromStatus() + ">" + history.getToStatus()).isEqualTo("NEW>TEST_BOOKED"));

        String bulk = mvc.perform(post("/v1/admin/leads/bulk-delete").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[\"" + id + "\",\"nope\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.affectedIds[0]").value(id))
                .andExpect(jsonPath("$.data.skippedIds[0]").value("nope"))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(patch("/v1/admin/leads/" + id + "/status").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CALLED\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("LEAD_NOT_FOUND"));
        mvc.perform(post("/v1/admin/undo").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"undoToken\":\"" + JsonPath.read(bulk, "$.data.undoToken") + "\"}"))
                .andExpect(status().isOk());

        byte[] csv = mvc.perform(post("/v1/admin/leads/export").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[\"" + id + "\"]}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        String text = new String(csv, StandardCharsets.UTF_8);
        assertThat(text).startsWith("﻿\"Họ tên\",\"SĐT\"").contains("\"Nguyễn Tích Hợp\",\"0912000111\",\"PTE Core\",\"Hẹn test\"");
    }
}
