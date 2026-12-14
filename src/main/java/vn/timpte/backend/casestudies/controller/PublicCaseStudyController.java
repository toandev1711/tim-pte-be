package vn.timpte.backend.casestudies.controller;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.timpte.backend.casestudies.dto.PublicCaseStudyResponse;
import vn.timpte.backend.casestudies.service.CaseStudyService;
import vn.timpte.backend.common.response.ApiResponse;

/** Published stories for the website (BR-83). */
@RestController
@RequestMapping("/v1/public/case-studies")
public class PublicCaseStudyController {

    private final CaseStudyService caseStudyService;

    public PublicCaseStudyController(CaseStudyService caseStudyService) {
        this.caseStudyService = caseStudyService;
    }

    @GetMapping
    public ApiResponse<List<PublicCaseStudyResponse>> list(@RequestParam Map<String, String> params) {
        return ApiResponse.page(caseStudyService.publicList(params));
    }

    @GetMapping("/{key}")
    public ApiResponse<PublicCaseStudyResponse> get(@PathVariable String key) {
        return ApiResponse.ok(caseStudyService.publicGet(key));
    }
}
