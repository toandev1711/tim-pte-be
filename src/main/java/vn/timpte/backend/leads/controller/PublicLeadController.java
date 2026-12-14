package vn.timpte.backend.leads.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.common.util.LooseJson;
import vn.timpte.backend.leads.dto.LeadCreatedResponse;
import vn.timpte.backend.leads.service.LeadService;
import vn.timpte.backend.security.PublicRateLimiter;

/** The consultation forms of the website (UC-02); rate limited per IP. */
@RestController
public class PublicLeadController {

    private final LeadService leadService;
    private final PublicRateLimiter rateLimiter;

    public PublicLeadController(LeadService leadService, PublicRateLimiter rateLimiter) {
        this.leadService = leadService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/v1/public/leads")
    public ResponseEntity<ApiResponse<LeadCreatedResponse>> create(@RequestBody(required = false) JsonNode body, HttpServletRequest request) {
        JsonNode fields = LooseJson.object(body);
        rateLimiter.check(request);
        return ResponseEntity.status(201).body(ApiResponse.ok(leadService.create(fields)));
    }
}
