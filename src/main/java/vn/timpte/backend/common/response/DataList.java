package vn.timpte.backend.common.response;

import java.util.List;

/**
 * A whole list without paging, answered as {@code { "data": [...] }} (inside ApiResponse's own
 * {@code data}). This is the shape the website reads for public lists such as the question bank.
 */
public record DataList<T>(List<T> data) {

    public static <T> DataList<T> of(List<T> items) {
        return new DataList<>(items);
    }
}
