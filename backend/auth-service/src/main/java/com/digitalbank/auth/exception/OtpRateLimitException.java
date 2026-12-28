package com.digitalbank.auth.exception;

public class OtpRateLimitException extends RuntimeException {
    public OtpRateLimitException() {
        super("Please wait a minute before requesting another code.");
    }
}