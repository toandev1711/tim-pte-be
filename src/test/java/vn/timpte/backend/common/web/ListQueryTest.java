package vn.timpte.backend.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Paging parameters and the Vietnamese text order of the original API (ICU localeCompare 'vi'). */
class ListQueryTest {

    private static int sign(String x, String y) {
        return Integer.signum(ListQuery.compareText(x, y));
    }

    @Test
    void ordersTextLikeIcu() {
        assertThat(sign("1 tháng", "10 tuần")).isNegative();
        assertThat(sign("a-b", "ab")).isNegative();
        assertThat(sign("a b", "a,b")).isNegative();
        assertThat(sign("a-b", "a.b")).isNegative();
        assertThat(sign("PTE,Thử", "PTE Core")).isPositive();
        assertThat(sign("Đạt", "Dung")).isPositive();
        assertThat(sign("ă", "â")).isNegative();
        assertThat(sign("an", "Án")).isNegative();
        assertThat(sign("An", "an")).isPositive();
        assertThat(sign("Nguyễn An", "Nguyễn Anh")).isNegative();
        assertThat(sign("3–6 tháng", "3 tháng")).isPositive();
    }

    @Test
    void sortsNumbersNumericallyAndDescendingByDefault() {
        ListQuery query = ListQuery.from(Map.of("sort", "n"), "n:desc");
        assertThat(query.sort(List.of(2, 10, 1), n -> n)).containsExactly(10, 2, 1);
    }

    @Test
    void readsPagingLikeParseInt() {
        ListQuery query = ListQuery.from(Map.of("page", " 3.7", "pageSize", "500", "keyword", " lan "), "createdAt:desc");
        assertThat(query.page()).isEqualTo(3);
        assertThat(query.pageSize()).isEqualTo(100);
        assertThat(query.keyword()).isEqualTo("lan");
        assertThat(ListQuery.from(Map.of("page", "abc", "pageSize", "0"), "x:asc").page()).isEqualTo(1);
        assertThat(ListQuery.from(Map.of("pageSize", "0"), "x:asc").pageSize()).isEqualTo(10);
        assertThat(ListQuery.from(Map.of(), "x:asc").sortDesc()).isFalse();
    }
}
