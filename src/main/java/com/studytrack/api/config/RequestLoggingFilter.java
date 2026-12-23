package com.studytrack.api.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Gives each request an ID (returned in X-Request-ID and added to its log lines) and logs one line with method,
 * path, status and duration. Query strings, headers and bodies are never logged.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);
    private static final String HEADER = "X-Request-ID";
    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator"); // probed every few seconds
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String received = request.getHeader(HEADER);
        String id = received != null && SAFE_ID.matcher(received).matches()
                ? received : UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        MDC.put("requestId", id);
        response.setHeader(HEADER, id);
        long start = System.nanoTime();
        boolean completed = false;
        try {
            chain.doFilter(request, response);
            completed = true;
        } finally {
            int status = completed ? response.getStatus() : HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
            String path = request.getRequestURI().replaceAll("[\\r\\n\\p{Cntrl}]", "?");
            log.atLevel(status >= 500 ? org.slf4j.event.Level.ERROR
                            : status >= 400 ? org.slf4j.event.Level.WARN : org.slf4j.event.Level.INFO)
                    .log("{} {} status={} durationMs={}", request.getMethod(), path, status,
                            (System.nanoTime() - start) / 1_000_000);
            MDC.remove("requestId");
        }
    }
}
