package com.digitalbank.account.exception;

import org.springframework.http.HttpStatus;

public class AccountNotActiveException extends ApiException {
    public AccountNotActiveException(String accountNumber) {
        super(HttpStatus.CONFLICT, "Account " + accountNumber + " is not active, so it can't be frozen.");
    }
}