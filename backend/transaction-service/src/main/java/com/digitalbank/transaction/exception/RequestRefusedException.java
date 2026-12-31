package com.digitalbank.transaction.exception;

import org.springframework.http.HttpStatus;

/** Another service said no. Its status and message are passed on to the customer. */
public class RequestRefusedException extends ApiException {

    public RequestRefusedException(HttpStatus status, String message) {
        super(status, message);
    }

    public static RequestRefusedException unavailable() {
        return new RequestRefusedException(HttpStatus.SERVICE_UNAVAILABLE,
                "Service temporarily unavailable. No money has been moved. Please try again in a few minutes.");
    }
}