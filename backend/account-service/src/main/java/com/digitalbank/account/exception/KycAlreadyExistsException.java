package com.digitalbank.account.exception;

public class KycAlreadyExistsException extends RuntimeException {
    public KycAlreadyExistsException() {
        super("You already have a KYC application. Please check its status.");
    }
}