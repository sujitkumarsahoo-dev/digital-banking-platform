package com.digitalbank.auth.exception;

public class MobileNotVerifiedException extends RuntimeException {
    public MobileNotVerifiedException() {
        super("Please verify your mobile number with the OTP before completing registration.");
    }
}