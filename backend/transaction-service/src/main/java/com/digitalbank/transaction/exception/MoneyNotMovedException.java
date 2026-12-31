package com.digitalbank.transaction.exception;

/** We know for sure that no money moved. The message is written for the customer. */
public class MoneyNotMovedException extends RuntimeException {

    public MoneyNotMovedException(String message) {
        super(message);
    }

    public static MoneyNotMovedException unavailable() {
        return new MoneyNotMovedException("Service temporarily unavailable. No money has been moved. "
                + "Please try again in a few minutes.");
    }
}