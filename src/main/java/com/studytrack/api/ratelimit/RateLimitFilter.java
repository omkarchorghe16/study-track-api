package com.studytrack.api.ratelimit;

import tools.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.studytrack.api.exception.Problems;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Limits the expensive POSTs (AI calls and file imports) per client address: {@code app.rate-limit.per-minute}
 * of them, refilled evenly; 0 switches it off. Past the limit answers 429 with Retry-After.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);
    /** What follows /api/v1/. Kept as separate simple patterns: one long one invites catastrophic backtracking. */
    private static final List<Pattern> EXPENSIVE = Stream.of(
                    "imports(/.*)?", "documents", "discussions(/.*)?", "items/[^/]+/explanation(/.*)?", "items/[^/]+/grade",
                    "topics/[^/]+/lesson",
                    "settings/llm/test", "admin/catalog/import", "admin/catalog/documents/preview",
                    "admin/catalog/questions/import",
                    "admin/catalog/explanations(/.*)?", "admin/catalog/subtopics/[^/]+/drafts",
                    "admin/catalog/topics/[^/]+/subtopics/missing", "admin/catalog/topics/[^/]+/questions/extract",
                    "admin/catalog/roles", "admin/catalog/roles/suggestions", "admin/catalog/roles/[^/]+/topics")
            .map(path -> Pattern.compile("/api/v1/" + path + "/?"))
            .toList();

    private final int perMinute;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meters;
    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
            .maximumSize(10_000)
            .expireAfterAccess(Duration.ofMinutes(10))
            .build();

    public RateLimitFilter(@Value("${app.rate-limit.per-minute:60}") int perMinute, ObjectMapper objectMapper,
                           MeterRegistry meters) {
        this.perMinute = perMinute;
        this.objectMapper = objectMapper;
        this.meters = meters;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return perMinute <= 0 || !"POST".equals(request.getMethod())
                || EXPENSIVE.stream().noneMatch(pattern -> pattern.matcher(request.getRequestURI()).matches());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Bucket bucket = buckets.get(clientAddress(request), key -> Bucket.builder()
                .addLimit(limit -> limit.capacity(perMinute).refillGreedy(perMinute, Duration.ofMinutes(1)))
                .build());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        meters.counter("ratelimit.requests", "result", probe.isConsumed() ? "allowed" : "rejected").increment();
        if (probe.isConsumed()) {
            chain.doFilter(request, response);
            return;
        }
        long seconds = Math.max(1, Duration.ofNanos(probe.getNanosToWaitForRefill()).plusMillis(999).toSeconds());
        log.warn("Refused a request over the rate limit: perMinute={} retryAfterSeconds={}", perMinute, seconds);
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(seconds));
        objectMapper.writeValue(response.getOutputStream(), Problems.of(HttpStatus.TOO_MANY_REQUESTS,
                "Too many requests. Try again in " + seconds + " seconds.", Map.of()));
    }

    /** Behind nginx only the last X-Forwarded-For entry can be trusted: a caller can write anything before it. */
    private static String clientAddress(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.substring(forwarded.lastIndexOf(',') + 1).trim();
        }
        return request.getRemoteAddr();
    }
}
