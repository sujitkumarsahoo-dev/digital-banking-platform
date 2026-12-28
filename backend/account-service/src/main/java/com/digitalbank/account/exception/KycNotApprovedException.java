package com.digitalbank.account.exception;

public class KycNotApprovedException extends RuntimeException {
    public KycNotApprovedException() {
        super("Your KYC must be approved before you can open an account.");
    }
}