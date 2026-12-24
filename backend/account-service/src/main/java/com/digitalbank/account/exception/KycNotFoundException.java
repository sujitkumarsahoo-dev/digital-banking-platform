package com.digitalbank.account.exception;

public class KycNotFoundException extends RuntimeException {
    public KycNotFoundException() {
        super("No KYC application found. Please complete your KYC.");
    }
}