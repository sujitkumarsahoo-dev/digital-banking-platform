package com.digitalbank.auth.exception;

public class AccountLockedException extends RuntimeException {
    public AccountLockedException() {
        super("Too many failed attempts. Try again after 24 hours, or unlock now with OTP.");
    }
}