package com.digitalbank.account.exception;

import org.springframework.http.HttpStatus;

/** A wrong code, too many requests, or auth-service not answering. */
public class OtpException extends ApiException {

    public OtpException(HttpStatus status, String message) {
        super(status, message);
    }

    public static OtpException unavailable() {
        return new OtpException(HttpStatus.SERVICE_UNAVAILABLE,
                "Service temporarily unavailable. Please try again in a few minutes.");
    }
}