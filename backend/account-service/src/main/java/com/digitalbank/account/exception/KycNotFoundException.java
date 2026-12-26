package com.digitalbank.account.exception;

public class KycNotFoundException extends RuntimeException {

    /** For a customer looking at their own KYC. */
    public KycNotFoundException() {
        super("No KYC application found. Please complete your KYC.");
    }

    /** For staff looking up an application by id. */
    public KycNotFoundException(Long kycId) {
        super("KYC application " + kycId + " was not found.");
    }
}