package vn.timpte.backend.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Every business error the API returns (ADMIN_SPEC.md §10.5). The enum name is the {@code code}
 * field of the response, which the website and the admin read; the message is the Vietnamese
 * default shown to users (an {@link AppException} may give a more precise one).
 */
public enum ErrorCode {
    // 400 – 405
    BAD_REQUEST(HttpStatus.BAD_REQUEST, "Không đọc được dữ liệu gửi lên."),
    UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không đúng"),
    ACCOUNT_DISABLED(HttpStatus.FORBIDDEN, "Tài khoản đã bị vô hiệu hóa."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy đường dẫn API."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Phương thức không được hỗ trợ."),

    // 404 per resource
    POST_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy bài viết."),
    COURSE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy khóa học."),
    CASE_STUDY_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy câu chuyện."),
    TEST_QUESTION_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy câu hỏi."),
    LEAD_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy khách đăng ký (có thể đã bị xóa)."),
    TEST_ATTEMPT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy lượt kiểm tra (có thể đã bị xóa)."),
    REPORT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy báo cáo"),
    RECORDING_NOT_FOUND(HttpStatus.NOT_FOUND, "Không có bản ghi âm."),
    MEDIA_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tệp."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu."),

    // 409 conflicts
    ATTEMPT_ALREADY_SUBMITTED(HttpStatus.CONFLICT, "Bài đã nộp nên không sửa được nữa."),
    ATTEMPT_NOT_SUBMITTED(HttpStatus.CONFLICT, "Học viên chưa nộp bài (bỏ dở) nên chưa chấm được."),
    COURSE_IN_USE(HttpStatus.CONFLICT, "Khóa học đang được dùng nên chưa xóa được."),
    INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT, "Không chuyển được sang trạng thái này."),
    QUESTION_IN_USE(HttpStatus.CONFLICT, "Câu hỏi đã có bài làm nên không sửa nội dung tại chỗ. Hãy tạo câu mới và tắt câu này."),
    REPORT_NOT_GENERATED(HttpStatus.CONFLICT, "Cần xuất báo cáo trước khi đánh dấu đã gửi."),

    // 410 – 415
    UNDO_EXPIRED(HttpStatus.GONE, "Đã quá thời gian hoàn tác."),
    FILE_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "Tệp quá lớn."),
    UNSUPPORTED_FILE_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Định dạng chưa hỗ trợ."),

    // 422 business rules
    VALIDATION_FAILED(HttpStatus.UNPROCESSABLE_CONTENT, "Dữ liệu không hợp lệ"),
    CASE_STUDY_NOT_ELIGIBLE(HttpStatus.UNPROCESSABLE_CONTENT, "Chưa đủ điều kiện: cần xác minh kết quả và có đồng ý của học viên"),
    CONSENT_REQUIRED(HttpStatus.UNPROCESSABLE_CONTENT, "Vui lòng đồng ý để tiếp tục"),
    COURSE_RECOMMENDATION_REQUIRED(HttpStatus.UNPROCESSABLE_CONTENT, "Chọn ít nhất 1 khóa học đề xuất trước khi xuất báo cáo."),
    EVALUATION_INCOMPLETE(HttpStatus.UNPROCESSABLE_CONTENT, "Chưa chấm đủ để xuất báo cáo."),
    LISTEN_LIMIT_EXCEEDED(HttpStatus.UNPROCESSABLE_CONTENT, "Vượt quá số lượt nghe cho phép."),
    SCHEDULE_IN_PAST(HttpStatus.UNPROCESSABLE_CONTENT, "Thời điểm lên lịch phải ở tương lai"),
    TOO_MANY_COURSES(HttpStatus.UNPROCESSABLE_CONTENT, "Chọn quá nhiều khóa học."),

    // 429 / 500
    ACCOUNT_LOCKED(HttpStatus.TOO_MANY_REQUESTS, "Tài khoản tạm khóa do đăng nhập sai nhiều lần. Thử lại sau 15 phút."),
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "Bạn đã gửi quá nhiều lần. Vui lòng thử lại sau ít phút."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Máy chủ gặp lỗi, vui lòng thử lại.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    /** Default Vietnamese message. */
    public String message() {
        return message;
    }

    /** The code as the API returns it. */
    public String code() {
        return name();
    }
}
