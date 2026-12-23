package com.studytrack.api.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(NoSuchElementException.class)
    ResponseEntity<ProblemDetail> notFound(NoSuchElementException exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.NOT_FOUND.value(), "not found", request);
        return response(HttpStatus.NOT_FOUND, exception.getMessage(), Map.of());
    }

    // Without this, unknown paths reach the catch-all handler below and are reported as 500.
    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ProblemDetail> noRoute(NoResourceFoundException exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.NOT_FOUND.value(), "no route", request);
        return response(HttpStatus.NOT_FOUND, "No endpoint matches this path", Map.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ProblemDetail> uploadTooLarge(MaxUploadSizeExceededException exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.PAYLOAD_TOO_LARGE.value(), "upload too large", request);
        return response(HttpStatus.PAYLOAD_TOO_LARGE, "The uploaded file is too large", Map.of());
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ResponseEntity<ProblemDetail> missingPart(MissingServletRequestPartException exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.BAD_REQUEST.value(), "missing multipart part", request);
        return response(HttpStatus.BAD_REQUEST, "Missing multipart part: " + exception.getRequestPartName(), Map.of());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ProblemDetail> unsupportedMediaType(HttpMediaTypeNotSupportedException exception,
                                                  HttpServletRequest request) {
        logClientFailure(HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(), "unsupported content type", request);
        return response(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported request content type", Map.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ProblemDetail> badRequest(IllegalArgumentException exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.BAD_REQUEST.value(), "invalid argument", request);
        return response(HttpStatus.BAD_REQUEST, exception.getMessage(), Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> validation(MethodArgumentNotValidException exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.BAD_REQUEST.value(), "validation", request);
        Map<String, String> details = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors()
                .forEach(error -> details.put(error.getField(), error.getDefaultMessage()));
        return response(HttpStatus.BAD_REQUEST, "Request validation failed", details);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ProblemDetail> constraintViolation(ConstraintViolationException exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.BAD_REQUEST.value(), "validation", request);
        Map<String, String> details = new LinkedHashMap<>();
        exception.getConstraintViolations()
                .forEach(violation -> details.put(violation.getPropertyPath().toString(), violation.getMessage()));
        return response(HttpStatus.BAD_REQUEST, "Request validation failed", details);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<ProblemDetail> missingParameter(MissingServletRequestParameterException exception,
                                              HttpServletRequest request) {
        logClientFailure(HttpStatus.BAD_REQUEST.value(), "missing parameter", request);
        return response(HttpStatus.BAD_REQUEST, "Missing request parameter: " + exception.getParameterName(), Map.of());
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class,
            org.springframework.http.converter.HttpMessageNotReadableException.class})
    ResponseEntity<ProblemDetail> malformed(Exception exception, HttpServletRequest request) {
        logClientFailure(HttpStatus.BAD_REQUEST.value(), "malformed request", request);
        return response(HttpStatus.BAD_REQUEST, "Invalid request parameter or JSON body", Map.of());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> statusException(ResponseStatusException exception, HttpServletRequest request) {
        logClientFailure(exception.getStatusCode().value(), "request rejected", request);
        return ResponseEntity.status(exception.getStatusCode()).headers(exception.getHeaders())
                .body(Problems.of(exception.getStatusCode(), exception.getReason(), Map.of()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception exception, HttpServletRequest request) {
        // Spring's own request errors (wrong method, unsupported type, ...) keep the status they carry.
        if (exception instanceof ErrorResponse framework) {
            logClientFailure(framework.getStatusCode().value(), "request rejected", request);
            return ResponseEntity.status(framework.getStatusCode()).headers(framework.getHeaders())
                    .body(Problems.of(framework.getStatusCode(), framework.getBody().getDetail(), Map.of()));
        }
        log.error("Unhandled API exception: method={} path={}", request.getMethod(),
                sanitize(request.getRequestURI()), exception);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error", Map.of());
    }

    private void logClientFailure(int status, String category, HttpServletRequest request) {
        log.warn("API request failed: status={} category={} method={} path={}", status, category,
                request.getMethod(), sanitize(request.getRequestURI()));
    }

    private String sanitize(String value) {
        return value.replaceAll("[\\r\\n\\p{Cntrl}]", "?");
    }

    private ResponseEntity<ProblemDetail> response(HttpStatus status, String message, Map<String, String> details) {
        return ResponseEntity.status(status).body(Problems.of(status, message, details));
    }
}
