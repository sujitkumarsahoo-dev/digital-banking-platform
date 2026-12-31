package com.digitalbank.transaction.exception;

import org.springframework.http.HttpStatus;

public class InvalidIdempotencyKeyException extends ApiException {
    public InvalidIdempotencyKeyException() {
        super(HttpStatus.BAD_REQUEST, "Send an Idempotency-Key header with 1 to 64 characters.");
    }
}