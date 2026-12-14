package vn.timpte.backend.common.exception;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import vn.timpte.backend.common.response.ApiResponse;

/**
 * Turns every exception into the error form of {@link ApiResponse}: {@link AppException} keeps
 * its code, message and details; framework errors map to the matching {@link ErrorCode};
 * anything unexpected is logged and answered with INTERNAL_ERROR (no internals leak out).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<Void>> handleApp(AppException e) {
        return respond(e.getErrorCode(), e.getMessage(), e.getDetails());
    }

    /** Bean Validation on request DTOs: one detail per invalid field. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalid(MethodArgumentNotValidException e) {
        List<ErrorDetail> details = e.getBindingResult().getFieldErrors().stream()
                .map(error -> ErrorDetail.of(error.getField(), codeOf(error.getCode()), error.getDefaultMessage()))
                .toList();
        return respond(ErrorCode.VALIDATION_FAILED, details.isEmpty() ? null : details.getFirst().message(), details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadable(HttpMessageNotReadableException e) {
        return respond(ErrorCode.BAD_REQUEST, "Nội dung gửi lên không phải JSON hợp lệ.", List.of());
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, HttpMediaTypeNotSupportedException.class})
    public ResponseEntity<ApiResponse<Void>> handleBadRequest(Exception e) {
        return respond(ErrorCode.BAD_REQUEST, null, List.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoRoute(NoResourceFoundException e) {
        return respond(ErrorCode.NOT_FOUND, null, List.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethod(HttpRequestMethodNotSupportedException e) {
        ResponseEntity<ApiResponse<Void>> body = respond(ErrorCode.METHOD_NOT_ALLOWED, null, List.of());
        return e.getSupportedHttpMethods() == null ? body
                : ResponseEntity.status(body.getStatusCode()).allow(e.getSupportedHttpMethods().toArray(org.springframework.http.HttpMethod[]::new)).body(body.getBody());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleTooLarge(MaxUploadSizeExceededException e) {
        return respond(ErrorCode.FILE_TOO_LARGE, null, List.of());
    }

    /** A multipart body that cannot be read (no boundary, cut off…); size limits are handled above. */
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadMultipart(MultipartException e) {
        return respond(ErrorCode.BAD_REQUEST, "Không đọc được tệp gửi lên.", List.of());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoFile(MissingServletRequestPartException e) {
        return respond(ErrorCode.VALIDATION_FAILED, "Chưa chọn tệp.", List.of(ErrorDetail.of(e.getRequestPartName(), "REQUIRED", "Chưa chọn tệp.")));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleDenied(AccessDeniedException e) {
        return respond(ErrorCode.FORBIDDEN, null, List.of());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(AuthenticationException e) {
        return respond(ErrorCode.UNAUTHENTICATED, null, List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception e) {
        log.error("Unexpected error", e);
        return respond(ErrorCode.INTERNAL_ERROR, null, List.of());
    }

    public static ResponseEntity<ApiResponse<Void>> respond(ErrorCode code, String message, List<ErrorDetail> details) {
        return ResponseEntity.status(code.status()).header("Cache-Control", "no-store").body(ApiResponse.error(code, message, details));
    }

    /** Bean Validation constraint names → the API's detail codes. */
    private static String codeOf(String constraint) {
        if (constraint == null) return "INVALID";
        return switch (constraint) {
            case "NotNull", "NotBlank", "NotEmpty" -> "REQUIRED";
            case "Size", "Min", "Max", "Positive", "PositiveOrZero", "DecimalMin", "DecimalMax" -> "OUT_OF_RANGE";
            case "Email" -> "INVALID_EMAIL";
            case "AssertTrue" -> "MUST_BE_TRUE";
            default -> "INVALID";
        };
    }
}
