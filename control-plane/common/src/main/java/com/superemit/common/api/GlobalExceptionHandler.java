package com.superemit.common.api;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ProblemDetail handleApiException(ApiException ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(ex.getStatus(), ex.getMessage());
        pd.setType(URI.create(ex.getErrorType()));
        pd.setTitle(ex.getStatus().getReasonPhrase());
        pd.setInstance(URI.create(request.getRequestURI()));
        enrich(pd, List.of());
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
        pd.setType(URI.create("https://super-emit.com/errors/validation-failed"));
        pd.setTitle("Bad Request");
        pd.setInstance(URI.create(request.getRequestURI()));
        List<Map<String, String>> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toViolation)
                .toList();
        enrich(pd, violations);
        return pd;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
        pd.setType(URI.create("https://super-emit.com/errors/internal-error"));
        pd.setTitle("Internal Server Error");
        pd.setInstance(URI.create(request.getRequestURI()));
        enrich(pd, List.of());
        return pd;
    }

    private Map<String, String> toViolation(FieldError err) {
        return Map.of(
                "field", err.getField(),
                "message", err.getDefaultMessage() != null ? err.getDefaultMessage() : "invalid"
        );
    }

    private static void enrich(ProblemDetail pd, List<Map<String, String>> violations) {
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        pd.setProperty("correlationId", correlationId != null ? correlationId : "req-unknown");
        pd.setProperty("timestamp", Instant.now().toString());
        pd.setProperty("violations", violations);
    }
}
