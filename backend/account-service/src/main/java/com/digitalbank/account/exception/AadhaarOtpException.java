package com.digitalbank.account.exception;

import org.springframework.http.HttpStatus;

/** Everything that can go wrong while verifying an Aadhaar number. */
public class AadhaarOtpException extends ApiException {

    private AadhaarOtpException(HttpStatus status, String message) {
        super(status, message);
    }

    public static AadhaarOtpException tooSoon() {
        return new AadhaarOtpException(HttpStatus.TOO_MANY_REQUESTS,
                "Please wait a minute before asking for another code.");
    }

    /** One message for every failure, so nobody learns which part was wrong. */
    public static AadhaarOtpException invalidCode() {
        return new AadhaarOtpException(HttpStatus.BAD_REQUEST, "The code is wrong or has expired.");
    }

    public static AadhaarOtpException notVerified() {
        return new AadhaarOtpException(HttpStatus.BAD_REQUEST, "Please verify your Aadhaar with the OTP first.");
    }
}