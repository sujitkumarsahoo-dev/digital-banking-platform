package com.digitalbank.account.exception;

public class AccountAlreadyExistsException extends RuntimeException {
    public AccountAlreadyExistsException(String type) {
        super("You already have a " + type + " account.");
    }
}