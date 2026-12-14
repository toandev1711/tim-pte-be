package vn.timpte.backend.common.response;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * One page of a list (BR-91): the items and {@code meta} = page, pageSize, totalItems,
 * totalPages plus any counters of the list (e.g. {@code statusCounts}).
 */
public record PageResult<T>(List<T> data, Map<String, Object> meta) {

    /** Cuts {@code items} (already filtered and sorted) to the requested page. */
    public static <T> PageResult<T> of(List<T> items, int page, int pageSize, Map<String, Object> extraMeta) {
        int totalItems = items.size();
        int totalPages = Math.max(1, (int) Math.ceil(totalItems / (double) pageSize));
        int from = Math.min(totalItems, (page - 1) * pageSize);
        int to = Math.min(totalItems, from + pageSize);
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("page", page);
        meta.put("pageSize", pageSize);
        meta.put("totalItems", totalItems);
        meta.put("totalPages", totalPages);
        if (extraMeta != null) meta.putAll(extraMeta);
        return new PageResult<>(List.copyOf(items.subList(from, to)), meta);
    }

    public static <T> PageResult<T> of(List<T> items, int page, int pageSize) {
        return of(items, page, pageSize, null);
    }

    public <R> PageResult<R> map(Function<T, R> mapper) {
        return new PageResult<>(data.stream().map(mapper).toList(), meta);
    }
}
