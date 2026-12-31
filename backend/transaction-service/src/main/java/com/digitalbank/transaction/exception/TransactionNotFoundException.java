package com.digitalbank.transaction.exception;

import org.springframework.http.HttpStatus;

public class TransactionNotFoundException extends ApiException {
    public TransactionNotFoundException() {
        super(HttpStatus.NOT_FOUND, "Transaction not found.");
    }
}