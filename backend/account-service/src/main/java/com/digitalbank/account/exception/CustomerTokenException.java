package com.digitalbank.account.exception;

import org.springframework.http.HttpStatus;

public class CustomerTokenException extends ApiException {
    public CustomerTokenException() {
        super(HttpStatus.UNAUTHORIZED, "The customer token is missing, expired or not valid.");
    }
}