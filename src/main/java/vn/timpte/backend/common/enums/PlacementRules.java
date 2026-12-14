package vn.timpte.backend.common.enums;

import java.util.List;
import java.util.Map;

/** Placement-test rules (FN-04, PLACEMENT_RULES in src/config/enums.js). */
public final class PlacementRules {

    private PlacementRules() {
    }

    public static final Map<String, List<String>> SKILLS = Map.of(
            "PTE_24_42", List.of("SPEAKING", "LISTENING"),
            "PTE_43_PLUS", List.of("SPEAKING", "LISTENING", "READING", "WRITING"));
    public static final Map<String, Integer> WFD_LISTEN_LIMIT = Map.of("PTE_24_42", 3, "PTE_43_PLUS", 2);
    public static final Map<String, List<Integer>> WFD_LEVEL_THRESHOLDS = Map.of("PTE_24_42", List.of(8, 13, 16), "PTE_43_PLUS", List.of(14, 23, 28));
    public static final int READING_LEVEL_1_MAX = 6;
    public static final int READING_QUESTION_COUNT = 12;
    public static final Map<String, Integer> DEFAULT_TARGET = Map.of("PTE_24_42", 36, "PTE_43_PLUS", 50);
    public static final List<Integer> TARGET_BUCKETS = List.of(30, 36, 43, 50, 59, 65);
    public static final int MAX_RECOMMENDED_COURSES = 3;
    public static final int RESULT_DUE_HOURS = 24;
}
