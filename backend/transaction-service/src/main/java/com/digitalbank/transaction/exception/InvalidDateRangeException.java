package com.digitalbank.transaction.exception;

import org.springframework.http.HttpStatus;

public class InvalidDateRangeException extends ApiException {

    private InvalidDateRangeException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public static InvalidDateRangeException fromAfterTo() {
        return new InvalidDateRangeException("The from date must not be after the to date.");
    }

    public static InvalidDateRangeException tooOld() {
        return new InvalidDateRangeException(
                "Only the last 1 year is shown online. Please visit a branch for older transactions.");
    }
}