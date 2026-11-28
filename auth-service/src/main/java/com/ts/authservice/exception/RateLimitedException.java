package com.ts.authservice.exception;

public class RateLimitedException extends ApiException {

    public RateLimitedException() {
        super(ErrorCode.RATE_LIMITED);
    }
}