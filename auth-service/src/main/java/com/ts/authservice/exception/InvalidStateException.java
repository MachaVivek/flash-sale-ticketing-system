package com.ts.authservice.exception;

public class InvalidStateException extends ApiException {

    public InvalidStateException(String message) {
        super(ErrorCode.INVALID_STATE, message);
    }
}