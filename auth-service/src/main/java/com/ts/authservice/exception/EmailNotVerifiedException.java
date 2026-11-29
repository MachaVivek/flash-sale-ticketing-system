package com.ts.authservice.exception;

public class EmailNotVerifiedException extends ApiException {

    public EmailNotVerifiedException() {
        super(ErrorCode.EMAIL_NOT_VERIFIED);
    }
}