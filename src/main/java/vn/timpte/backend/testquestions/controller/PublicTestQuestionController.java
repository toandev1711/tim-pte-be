package vn.timpte.backend.testquestions.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.common.response.DataList;
import vn.timpte.backend.testquestions.dto.TestQuestionPublicResponse;
import vn.timpte.backend.testquestions.service.TestQuestionService;

/** The active questions for the website's placement test. */
@RestController
public class PublicTestQuestionController {

    private final TestQuestionService service;

    public PublicTestQuestionController(TestQuestionService service) {
        this.service = service;
    }

    /** {@code { data: [...] }}: every active question, without paging. */
    @GetMapping("/v1/public/test-questions")
    public ApiResponse<DataList<TestQuestionPublicResponse>> list(@RequestParam(required = false) String testType) {
        return ApiResponse.ok(DataList.of(service.publicList(testType)));
    }
}
