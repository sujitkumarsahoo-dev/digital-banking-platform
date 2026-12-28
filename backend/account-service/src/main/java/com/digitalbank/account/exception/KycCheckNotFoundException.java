package com.digitalbank.account.exception;

public class KycCheckNotFoundException extends RuntimeException {
    public KycCheckNotFoundException(Long kycId, String checkName) {
        super("Check " + checkName + " was not found for KYC application " + kycId + ".");
    }
}