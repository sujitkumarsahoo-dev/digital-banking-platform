package com.digitalbank.transaction.exception;

import org.springframework.http.HttpStatus;

public class TransferExpiredException extends ApiException {
    public TransferExpiredException() {
        super(HttpStatus.CONFLICT, "This transfer has expired. No money has been moved. Please start again.");
    }
}