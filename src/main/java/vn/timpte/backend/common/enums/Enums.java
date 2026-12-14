package vn.timpte.backend.common.enums;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The value lists of ADMIN_SPEC.md §7 (stored value → Vietnamese label), in display order. Same
 * content as the website's src/config/enums.js; {@code GET /v1/admin/lookups} serves them so the
 * admin never hard-codes a label.
 */
public final class Enums {

    private Enums() {
    }

    private static Map<String, String> of(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) map.put(pairs[i], pairs[i + 1]);
        return java.util.Collections.unmodifiableMap(map);
    }

    public static final Map<String, String> POST_CATEGORY = of("EXAM_DISCOVERY", "Khám phá bài thi PTE", "PTE_NEWS", "Tin tức PTE", "STUDY_TIPS", "Kinh nghiệm học & thi");
    public static final Map<String, String> POST_STATUS = of("DRAFT", "Nháp", "SCHEDULED", "Lên lịch", "PUBLISHED", "Đã đăng");
    public static final Map<String, String> MEDIA_TYPE = of("IMAGE", "Ảnh", "VIDEO", "Video", "AUDIO", "Âm thanh");
    public static final Map<String, String> COURSE_GROUP = of("PTE", "PTE", "IELTS", "IELTS", "SCHOOL", "Học sinh", "SKILLS", "Kỹ năng");
    public static final Map<String, String> PROGRAM_LINE = of("PTE_ACADEMIC", "PTE Academic", "PTE_CORE", "PTE Core", "INTENSIVE_PERSONALIZED", "Cấp tốc & cá nhân hoá");
    public static final Map<String, String> DURATION_MODE = of("MATRIX", "Bảng theo Target", "OPTIONS", "Phương án cố định", "NONE", "Xác định sau đánh giá");
    public static final Map<String, String> COURSE_PROFICIENCY = of("ZERO", "Mất gốc hoàn toàn", "BASIC", "Có nền cơ bản", "GOOD", "Nền khá tốt", "GREAT", "Nền rất tốt");
    public static final Map<String, String> CASE_STUDY_STATUS = of("DRAFT", "Nháp", "PUBLISHED", "Đã đăng");
    public static final Map<String, String> CASE_STUDY_DISPLAY_STATUS = of("DRAFT", "Nháp", "AWAITING_CONDITIONS", "Chờ điều kiện", "PUBLISHED", "Đã đăng");
    public static final Map<String, String> SOLUTION_GROUP = of("PRIORITY_SKILL", "Kỹ năng ưu tiên", "METHOD", "Phương pháp", "PLAN", "Kế hoạch");
    public static final Map<String, String> STUDY_PURPOSE = of("STUDY_ABROAD", "Du học", "IMMIGRATION", "Định cư", "WORK", "Làm việc", "GRADUATION", "Tốt nghiệp", "OTHER", "Khác");
    public static final Map<String, String> TEST_TYPE = of("PTE_24_42", "PTE 24–42", "PTE_43_PLUS", "PTE 43+");
    public static final Map<String, String> TEST_SECTION = of("READ_ALOUD", "Read Aloud", "REPEAT_SENTENCE", "Repeat Sentence", "WRITE_FROM_DICTATION", "Write From Dictation", "READING", "Reading", "WRITING", "Writing");
    public static final Map<String, String> SECTION_SKILL = of("READ_ALOUD", "Speaking", "REPEAT_SENTENCE", "Speaking", "WRITE_FROM_DICTATION", "Listening", "READING", "Reading", "WRITING", "Writing");
    public static final Map<String, Map<String, Integer>> EXPECTED_QUESTION_COUNTS = Map.of(
            "PTE_24_42", orderedCounts("READ_ALOUD", 1, "REPEAT_SENTENCE", 2, "WRITE_FROM_DICTATION", 2),
            "PTE_43_PLUS", orderedCounts("READ_ALOUD", 2, "REPEAT_SENTENCE", 2, "WRITE_FROM_DICTATION", 4, "READING", 12, "WRITING", 3));
    public static final List<String> AUDIO_SECTIONS = List.of("REPEAT_SENTENCE", "WRITE_FROM_DICTATION");
    public static final Map<String, String> AUDIENCE_ICON = of(
            "sprout", "Mầm cây", "headphones", "Tai nghe", "book-open", "Sách mở", "target", "Mục tiêu", "compass", "La bàn",
            "mic", "Micro", "pen-line", "Bút", "graduation-cap", "Mũ tốt nghiệp", "file-text", "Tài liệu", "search", "Kính lúp",
            "library", "Thư viện", "layers", "Các lớp", "timer", "Đồng hồ bấm giờ", "plane", "Máy bay", "briefcase", "Cặp công việc",
            "calendar", "Lịch", "refresh", "Làm mới", "user-check", "Người đã xác nhận", "clock", "Đồng hồ", "trending-up", "Tăng trưởng",
            "lightbulb", "Bóng đèn", "users", "Nhóm người", "shield-check", "Khiên", "sparkles", "Lấp lánh");
    public static final Map<String, String> PUBLISH_CHECK = of("HAS_TITLE", "Có tiêu đề", "EXCERPT_MIN_40", "Mô tả ngắn từ 40 ký tự", "HAS_COVER", "Có ảnh bìa hoặc video",
            "BODY_MIN_100_WORDS", "Nội dung từ 100 từ", "META_TITLE_MAX_60", "Meta title 1–60 ký tự", "META_DESCRIPTION_MAX_160", "Meta description 1–160 ký tự");

    // customers (FN-03, FN-04)
    public static final Map<String, String> LEAD_STATUS = of("NEW", "Mới", "CALLED", "Đã gọi", "TEST_BOOKED", "Hẹn test", "ENROLLED", "Đã đăng ký",
            "UNREACHABLE", "Không liên hệ được", "NOT_INTERESTED", "Không có nhu cầu", "DUPLICATE", "Trùng");
    public static final List<String> LEAD_BULK_STATUSES = List.of("CALLED", "TEST_BOOKED", "ENROLLED");
    public static final Map<String, String> TIMEFRAME = of("UNDER_1_MONTH", "Dưới 1 tháng", "ONE_TO_THREE_MONTHS", "1–3 tháng", "THREE_TO_SIX_MONTHS", "3–6 tháng",
            "OVER_6_MONTHS", "Trên 6 tháng", "UNDECIDED", "Chưa xác định");
    public static final Map<String, String> TEST_ATTEMPT_STATUS = of("INFO", "Đã nhập thông tin", "IN_PROGRESS", "Đang làm bài", "SUBMITTED", "Đã nộp");
    public static final Map<String, String> TARGET_GROUP = of("TARGET_24_42", "PTE 24–42", "TARGET_43_PLUS", "PTE 43+", "UNDECIDED", "Chưa xác định");
    public static final Map<String, String> SKILL = of("SPEAKING", "Speaking", "LISTENING", "Listening", "READING", "Reading", "WRITING", "Writing");
    public static final Map<String, String> PROFICIENCY_LEVEL = of("1", "Mất gốc", "2", "Có nền cơ bản", "3", "Có nền khá tốt", "4", "Có nền rất tốt");
    public static final Map<String, String> GRADING_STATUS = of("ABANDONED", "Bỏ dở", "NOT_GRADED", "Chưa chấm", "GRADING", "Đang chấm", "REPORT_SENT", "Đã gửi link");
    public static final Map<String, String> RESULT_STATUS = of("RECONSIDERING", "Suy nghĩ lại", "FEE_PENDING", "Cần thu học phí", "FEE_PAID", "Đã đóng học phí");
    public static final Map<String, String> RESULT_CHANNEL = of("ZALO", "Zalo", "GMAIL", "Gmail");
    public static final Map<String, String> CLASS_MODE = of("GROUP", "Lớp nhóm", "ONE_ON_ONE", "Lớp 1-1");
    public static final Map<String, String> GRADER_TYPE = of("TEACHER", "GV chấm", "AUTO", "Máy chấm");
    public static final Map<String, String> FEEDBACK_KEY = of("LEVEL_SUMMARY", "Tổng kết trình độ", "SPEAKING", "Speaking", "LISTENING", "Listening",
            "READING", "Reading", "WRITING", "Writing", "ORIENTATION", "Định hướng học tập");

    /** Every list by the name the admin uses ({@code lookups.enums.PostStatus}…), in the original order. */
    public static final Map<String, Map<String, String>> ALL;

    static {
        Map<String, Map<String, String>> all = new LinkedHashMap<>();
        all.put("PostCategory", POST_CATEGORY);
        all.put("PostStatus", POST_STATUS);
        all.put("MediaType", MEDIA_TYPE);
        all.put("CourseGroup", COURSE_GROUP);
        all.put("ProgramLine", PROGRAM_LINE);
        all.put("DurationMode", DURATION_MODE);
        all.put("CourseProficiency", COURSE_PROFICIENCY);
        all.put("CaseStudyStatus", CASE_STUDY_STATUS);
        all.put("CaseStudyDisplayStatus", CASE_STUDY_DISPLAY_STATUS);
        all.put("SolutionGroup", SOLUTION_GROUP);
        all.put("StudyPurpose", STUDY_PURPOSE);
        all.put("TestType", TEST_TYPE);
        all.put("TestSection", TEST_SECTION);
        all.put("LeadStatus", LEAD_STATUS);
        all.put("Timeframe", TIMEFRAME);
        all.put("TestAttemptStatus", TEST_ATTEMPT_STATUS);
        all.put("TargetGroup", TARGET_GROUP);
        all.put("Skill", SKILL);
        all.put("ProficiencyLevel", PROFICIENCY_LEVEL);
        all.put("GradingStatus", GRADING_STATUS);
        all.put("ResultStatus", RESULT_STATUS);
        all.put("ResultChannel", RESULT_CHANNEL);
        all.put("ClassMode", CLASS_MODE);
        all.put("GraderType", GRADER_TYPE);
        all.put("FeedbackKey", FEEDBACK_KEY);
        ALL = java.util.Collections.unmodifiableMap(all);
    }

    /** {@code labels[value]}, else the value itself, else "" (like labelOf in enums.js). */
    public static String labelOf(Map<String, String> labels, Object value) {
        if (value == null) return "";
        String key = String.valueOf(value);
        if (key.isEmpty()) return "";
        return labels.getOrDefault(key, key);
    }

    /** [{ value, label }] in order. */
    public static List<Map<String, String>> options(Map<String, String> labels) {
        List<Map<String, String>> out = new ArrayList<>();
        labels.forEach((value, label) -> {
            Map<String, String> option = new LinkedHashMap<>();
            option.put("value", value);
            option.put("label", label);
            out.add(option);
        });
        return out;
    }

    private static Map<String, Integer> orderedCounts(Object... pairs) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) map.put((String) pairs[i], (Integer) pairs[i + 1]);
        return java.util.Collections.unmodifiableMap(map);
    }
}
