package vn.timpte.backend.testattempts.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.response.ApiResponse;
import vn.timpte.backend.common.response.DataList;
import vn.timpte.backend.common.util.JsCoercion;
import vn.timpte.backend.security.PublicRateLimiter;
import vn.timpte.backend.testattempts.dto.AnswerSaved;
import vn.timpte.backend.testattempts.dto.AnswerUpload;
import vn.timpte.backend.testattempts.dto.AttemptCreated;
import vn.timpte.backend.testattempts.dto.GuestAttemptView;
import vn.timpte.backend.testattempts.dto.PublicQuestionView;
import vn.timpte.backend.testattempts.service.PlacementTestService;

/**
 * The learner's attempt on the website (UC-04). Every call but the creation carries the
 * {@code X-Attempt-Token} issued on creation.
 */
@RestController
@RequestMapping("/v1/public/test-attempts")
public class PublicTestAttemptController {

    static final String TOKEN_HEADER = "X-Attempt-Token";
    /** JSON bodies are read up to 2 MB; a multipart answer may carry a 5 MB recording plus its fields. */
    private static final int MAX_JSON_BYTES = 2 * 1024 * 1024;
    private static final long MAX_ANSWER_BODY_BYTES = 5L * 1024 * 1024 + 64 * 1024;

    private final PlacementTestService service;
    private final PublicRateLimiter rateLimiter;

    public PublicTestAttemptController(PlacementTestService service, PublicRateLimiter rateLimiter) {
        this.service = service;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AttemptCreated>> create(@RequestBody(required = false) byte[] body, HttpServletRequest request) {
        ObjectNode fields = JsCoercion.jsonBody(body);
        rateLimiter.check(request);
        return ResponseEntity.status(201).body(ApiResponse.ok(service.create(fields)));
    }

    /** {@code { data: [...] }}: the questions of the chosen test. */
    @GetMapping("/{id}/questions")
    public ApiResponse<DataList<PublicQuestionView>> questions(@PathVariable String id, @RequestHeader(value = TOKEN_HEADER, required = false) String token) {
        return ApiResponse.ok(DataList.of(service.questions(id, token)));
    }

    @PatchMapping("/{id}")
    public ApiResponse<GuestAttemptView> update(@PathVariable String id, @RequestHeader(value = TOKEN_HEADER, required = false) String token,
                                                @RequestBody(required = false) byte[] body) {
        return ApiResponse.ok(service.update(id, token, JsCoercion.jsonBody(body)));
    }

    /**
     * JSON, or multipart/form-data with the recording in {@code audio} (Read Aloud, Repeat
     * Sentence) and the other fields as text. A JSON body is read first (400 when it is not
     * JSON); a multipart one only after the attempt and question checks: 413 above 5 MB + 64 KB,
     * 400 when it cannot be read.
     */
    @PutMapping("/{id}/answers/{questionId}")
    public ApiResponse<AnswerSaved> saveAnswer(@PathVariable String id, @PathVariable String questionId,
                                               @RequestHeader(value = TOKEN_HEADER, required = false) String token,
                                               HttpServletRequest request) throws IOException {
        String type = request.getContentType() == null ? "" : request.getContentType();
        Supplier<AnswerUpload> body;
        if (type.startsWith("multipart/form-data")) {
            body = () -> readMultipart(request);
        } else {
            ObjectNode fields;
            try (InputStream in = request.getInputStream()) {
                fields = JsCoercion.jsonBody(in.readNBytes(MAX_JSON_BYTES + 1));
            }
            body = () -> new AnswerUpload(fields, null);
        }
        return ApiResponse.ok(service.saveAnswer(id, token, questionId, body));
    }

    @PostMapping("/{id}/submit")
    public ApiResponse<GuestAttemptView> submit(@PathVariable String id, @RequestHeader(value = TOKEN_HEADER, required = false) String token,
                                                @RequestBody(required = false) byte[] body) {
        JsCoercion.jsonBody(body);
        return ApiResponse.ok(service.submit(id, token));
    }

    /** Text parts become fields (the last one of a name wins); the first part named "audio" is the recording if it is a file. */
    private static AnswerUpload readMultipart(HttpServletRequest request) {
        if (request.getContentLengthLong() > MAX_ANSWER_BODY_BYTES) throw new AppException(ErrorCode.FILE_TOO_LARGE, "Tệp quá lớn.");
        try {
            ObjectNode fields = JsCoercion.emptyObject();
            AnswerUpload.Audio audio = null;
            boolean audioSeen = false;
            for (Part part : request.getParts()) {
                boolean file = part.getSubmittedFileName() != null;
                if ("audio".equals(part.getName()) && !audioSeen) {
                    audioSeen = true;
                    if (file) {
                        try (InputStream in = part.getInputStream()) {
                            audio = new AnswerUpload.Audio(part.getContentType(), in.readAllBytes());
                        }
                    }
                }
                if (!file) {
                    try (InputStream in = part.getInputStream()) {
                        fields.put(part.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
                    }
                }
            }
            return new AnswerUpload(fields, audio);
        } catch (IOException | jakarta.servlet.ServletException | org.springframework.web.multipart.MultipartException | IllegalStateException e) {
            throw new AppException(ErrorCode.BAD_REQUEST, "Không đọc được dữ liệu gửi lên.");
        }
    }
}
