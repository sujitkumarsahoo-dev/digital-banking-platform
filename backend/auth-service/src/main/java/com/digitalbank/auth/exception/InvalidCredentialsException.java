package com.digitalbank.auth.exception;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Invalid mobile/email or password.");
    }
}