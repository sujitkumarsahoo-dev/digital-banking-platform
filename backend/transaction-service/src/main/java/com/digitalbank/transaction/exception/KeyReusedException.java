package com.digitalbank.transaction.exception;

import org.springframework.http.HttpStatus;

public class KeyReusedException extends ApiException {
    public KeyReusedException() {
        super(HttpStatus.CONFLICT, "This Idempotency-Key was already used for a different request.");
    }
}