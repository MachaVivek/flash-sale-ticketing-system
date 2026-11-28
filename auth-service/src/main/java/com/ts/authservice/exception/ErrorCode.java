package com.ts.authservice.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Validation failed."),
    INVALID_OR_EXPIRED_TOKEN(HttpStatus.BAD_REQUEST, "Token is invalid or has expired."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Authentication is required."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Invalid email or password."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "You do not have permission to perform this action."),
    EMAIL_NOT_VERIFIED(HttpStatus.FORBIDDEN, "Please verify your email address before logging in."),
    USER_BLOCKED(HttpStatus.FORBIDDEN, "Your account has been blocked."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Resource not found."),
    INVALID_STATE(HttpStatus.CONFLICT, "Action is not allowed in the current state."),
    EMAIL_ALREADY_REGISTERED(HttpStatus.CONFLICT, "An account with this email already exists."),
    WRONG_CURRENT_PASSWORD(HttpStatus.UNPROCESSABLE_CONTENT, "Current password is incorrect."),
    RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "Too many requests. Please try again later."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");

    private final HttpStatus httpStatus;
    private final String defaultMessage;
}