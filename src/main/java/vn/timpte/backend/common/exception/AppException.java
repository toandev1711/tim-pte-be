package vn.timpte.backend.common.exception;

import java.util.List;

/**
 * The one exception services throw for a business error: an {@link ErrorCode}, a message
 * (the code's default unless given) and optional per-field details. The global handler turns
 * it into an {@code ApiResponse} with the code's HTTP status.
 */
public class AppException extends RuntimeException {

    private final ErrorCode errorCode;
    private final transient List<ErrorDetail> details;

    public AppException(ErrorCode errorCode) {
        this(errorCode, errorCode.message(), List.of());
    }

    public AppException(ErrorCode errorCode, String message) {
        this(errorCode, message, List.of());
    }

    public AppException(ErrorCode errorCode, String message, List<ErrorDetail> details) {
        super(message == null || message.isBlank() ? errorCode.message() : message);
        this.errorCode = errorCode;
        this.details = details == null ? List.of() : List.copyOf(details);
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public List<ErrorDetail> getDetails() {
        return details;
    }

    /** 422 VALIDATION_FAILED; the message is the first detail's message when it has one. */
    public static AppException validation(List<ErrorDetail> details) {
        String first = details.isEmpty() ? null : details.getFirst().message();
        return new AppException(ErrorCode.VALIDATION_FAILED, first, details);
    }

    public static AppException validation(String message, List<ErrorDetail> details) {
        return new AppException(ErrorCode.VALIDATION_FAILED, message, details);
    }
}
