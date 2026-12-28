package com.digitalbank.account.exception;

public class UnderageException extends RuntimeException {
    public UnderageException() {
        super("You must be 18 or older to complete KYC online. Please visit a branch to open a student account.");
    }
}