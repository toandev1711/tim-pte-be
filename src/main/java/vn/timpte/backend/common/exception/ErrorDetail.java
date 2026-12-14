package vn.timpte.backend.common.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * One problem of a request, usually one per invalid field: {@code { field, code, message }}
 * (codes such as REQUIRED, INVALID, OUT_OF_RANGE, TAKEN).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorDetail(String field, String code, String message) {

    public static ErrorDetail of(String field, String code, String message) {
        return new ErrorDetail(field, code, message);
    }

    public static ErrorDetail of(String field, String code) {
        return new ErrorDetail(field, code, null);
    }
}
