package com.ts.authservice.exception;

public class InvalidOrExpiredTokenException extends ApiException {

    public InvalidOrExpiredTokenException() {
        super(ErrorCode.INVALID_OR_EXPIRED_TOKEN);
    }
}