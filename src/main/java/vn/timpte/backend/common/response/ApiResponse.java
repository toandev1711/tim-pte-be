package vn.timpte.backend.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.exception.ErrorDetail;
import vn.timpte.backend.common.util.Times;

/**
 * Envelope of every JSON response.
 *
 * <pre>
 * success: { "success": true,  "code": "OK", "message": "Thành công", "data": …, "meta": {…}?, "timestamp": "…" }
 * error:   { "success": false, "code": "VALIDATION_FAILED", "message": "…", "details": [ {field, code, message} ], "timestamp": "…" }
 * </pre>
 *
 * {@code meta} is only present on lists (page, pageSize, totalItems, totalPages and the
 * list's counters); {@code details} only on errors.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, String code, String message, T data, Map<String, Object> meta,
                             List<ErrorDetail> details, String timestamp) {

    public static final String OK = "OK";
    private static final String OK_MESSAGE = "Thành công";

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, OK, OK_MESSAGE, data, null, null, now());
    }

    public static <T> ApiResponse<T> ok(T data, String message) {
        return new ApiResponse<>(true, OK, message, data, null, null, now());
    }

    /** A page of a list: {@code data} is the page's items, {@code meta} the totals and counters. */
    public static <T> ApiResponse<List<T>> page(PageResult<T> page) {
        return new ApiResponse<>(true, OK, OK_MESSAGE, page.data(), page.meta(), null, now());
    }

    public static ApiResponse<Void> error(ErrorCode code, String message, List<ErrorDetail> details) {
        return new ApiResponse<>(false, code.code(), message == null ? code.message() : message, null, null,
                details == null ? List.of() : details, now());
    }

    private static String now() {
        return Times.iso(Instant.now());
    }
}
