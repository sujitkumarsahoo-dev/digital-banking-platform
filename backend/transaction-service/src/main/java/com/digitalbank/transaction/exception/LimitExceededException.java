package com.digitalbank.transaction.exception;

import org.springframework.http.HttpStatus;

public class LimitExceededException extends ApiException {
    public LimitExceededException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}