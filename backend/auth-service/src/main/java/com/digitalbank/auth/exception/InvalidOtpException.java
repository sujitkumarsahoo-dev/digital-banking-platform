package com.digitalbank.auth.exception;

public class InvalidOtpException extends RuntimeException {
    public InvalidOtpException() {
        super("Invalid or expired code. Please try again or request a new code.");
    }
}