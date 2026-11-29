package com.ts.authservice.exception;

public class UserBlockedException extends ApiException {

    public UserBlockedException() {
        super(ErrorCode.USER_BLOCKED);
    }
}