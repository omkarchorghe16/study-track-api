package com.studytrack.api.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

import java.time.Instant;
import java.util.Map;

/**
 * Builds the one error body every call answers with: an RFC 9457 problem (application/problem+json) plus
 * {@code message} (same text as {@code detail}), {@code details} (field to message) and {@code timestamp}.
 */
public final class Problems {
    private Problems() {
    }

    public static ProblemDetail of(HttpStatusCode status, String message, Map<String, String> details) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, message);
        problem.setTitle(status instanceof HttpStatus known ? known.getReasonPhrase() : null);
        problem.setProperty("message", message);
        problem.setProperty("details", details);
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}
