package com.digitalbank.account.exception;

public class SameReviewerException extends RuntimeException {
    public SameReviewerException() {
        super("The maker and the checker must be different people.");
    }
}