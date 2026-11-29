package com.ts.authservice.exception;

import lombok.Getter;

@Getter
public class RateLimitedException extends ApiException {

    private final Long retryAfterSeconds;

    public RateLimitedException() {
        super(ErrorCode.RATE_LIMITED);
        this.retryAfterSeconds = null;
    }

    public RateLimitedException(long retryAfterSeconds) {
        super(ErrorCode.RATE_LIMITED, "Too many failed login attempts. Try again later.");
        this.retryAfterSeconds = retryAfterSeconds;
    }
}