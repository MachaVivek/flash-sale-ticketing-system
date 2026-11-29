package com.ts.authservice.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.http.HttpHeaders;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> handleApiException(
            ApiException ex,
            HttpServletRequest request) {

        ErrorCode errorCode = ex.getErrorCode();
        log.warn("API exception [{}]: {}", errorCode.name(), ex.getMessage());
        ProblemDetail problem = buildProblemDetail(errorCode, ex.getMessage(), ex.getDetails(), request);

        ResponseEntity.BodyBuilder response = ResponseEntity.status(errorCode.getHttpStatus());
        if (ex instanceof RateLimitedException rateLimited && rateLimited.getRetryAfterSeconds() != null) {
            response.header(HttpHeaders.RETRY_AFTER, String.valueOf(rateLimited.getRetryAfterSeconds()));
        }
        return response.body(problem);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        Map<String, Object> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        ProblemDetail problem = buildProblemDetail(
                ErrorCode.VALIDATION_FAILED,
                ErrorCode.VALIDATION_FAILED.getDefaultMessage(),
                fieldErrors,
                request
        );
        return ResponseEntity.status(ErrorCode.VALIDATION_FAILED.getHttpStatus()).body(problem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleUnreadableMessage(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        ProblemDetail problem = buildProblemDetail(
                ErrorCode.VALIDATION_FAILED,
                "Malformed or unreadable request body.",
                Map.of(),
                request
        );
        return ResponseEntity.status(ErrorCode.VALIDATION_FAILED.getHttpStatus()).body(problem);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpectedException(
            Exception ex,
            HttpServletRequest request) {
        log.error("Unhandled exception for {} {}", request.getMethod(), request.getRequestURI(), ex);
        ProblemDetail problem = buildProblemDetail(
                ErrorCode.INTERNAL_ERROR,
                ErrorCode.INTERNAL_ERROR.getDefaultMessage(),
                Map.of(),
                request
        );
        return ResponseEntity.status(ErrorCode.INTERNAL_ERROR.getHttpStatus()).body(problem);
    }

    private ProblemDetail buildProblemDetail(
            ErrorCode errorCode,
            String message,
            Map<String, Object> details,
            HttpServletRequest request) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(errorCode.getHttpStatus(), message);
        problem.setProperty("code", errorCode.name());
        if (details != null && !details.isEmpty()) {
            problem.setProperty("details", details);
        }
        problem.setProperty("requestId", resolveRequestId(request));
        return problem;
    }

    private String resolveRequestId(HttpServletRequest request) {
        String requestId = MDC.get("requestId");
        if (requestId != null && !requestId.isBlank()) {
            return requestId;
        }
        String headerId = request.getHeader("X-Request-Id");
        if (headerId != null && !headerId.isBlank()) {
            return headerId;
        }
        return UUID.randomUUID().toString().substring(0, 8);
    }
}