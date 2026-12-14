package vn.timpte.backend.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;

/**
 * Per-IP limit of public form posts (§11 [GIẢ ĐỊNH]: 10 per 10 minutes). Requests from this
 * machine without a forwarding header (the local dev proxy) are not counted.
 */
@Component
public class PublicRateLimiter {

    private final int max;
    private final long windowMillis;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    public PublicRateLimiter(@Value("${app.rate-limit.public-posts:10}") int max,
                             @Value("${app.rate-limit.window-minutes:10}") int windowMinutes) {
        this.max = max;
        this.windowMillis = windowMinutes * 60_000L;
    }

    /** Counts one public post of {@code request}; 429 TOO_MANY_REQUESTS over the limit. */
    public void check(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        String address = forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim() : request.getRemoteAddr();
        if ((forwarded == null || forwarded.isBlank()) && isLoopback(address)) return;
        long now = System.currentTimeMillis();
        Deque<Long> recent = hits.computeIfAbsent(address, key -> new ArrayDeque<>());
        synchronized (recent) {
            while (!recent.isEmpty() && now - recent.peekFirst() >= windowMillis) recent.pollFirst();
            if (recent.size() >= max) throw new AppException(ErrorCode.TOO_MANY_REQUESTS);
            recent.addLast(now);
        }
        if (hits.size() > 5000) hits.clear();
    }

    private static boolean isLoopback(String address) {
        return address == null || address.equals("::1") || address.equals("0:0:0:0:0:0:0:1") || address.startsWith("127.") || address.startsWith("::ffff:127.");
    }
}
