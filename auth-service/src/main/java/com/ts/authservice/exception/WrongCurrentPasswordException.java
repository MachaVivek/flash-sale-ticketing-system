package com.ts.authservice.exception;

public class WrongCurrentPasswordException extends ApiException {

    public WrongCurrentPasswordException() {
        super(ErrorCode.WRONG_CURRENT_PASSWORD, ErrorCode.WRONG_CURRENT_PASSWORD.getDefaultMessage());
    }
}