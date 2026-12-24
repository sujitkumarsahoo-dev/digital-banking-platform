package com.digitalbank.account.exception;

public class UnderageException extends RuntimeException {
    public UnderageException() {
        super("You must be at least 18 years old to open an account.");
    }
}