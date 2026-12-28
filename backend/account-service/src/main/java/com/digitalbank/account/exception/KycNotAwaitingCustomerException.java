package com.digitalbank.account.exception;

public class KycNotAwaitingCustomerException extends RuntimeException {
    public KycNotAwaitingCustomerException() {
        super("Your KYC application can't be changed now. Please check its status.");
    }
}