package com.digitalbank.transaction.exception;

import org.springframework.http.HttpStatus;

/** The customer has to wait until their last transaction has a result. */
public class StillProcessingException extends ApiException {

    private StillProcessingException(String message) {
        super(HttpStatus.CONFLICT, message);
    }

    public static StillProcessingException tryAgainIn(long minutes) {
        return new StillProcessingException("Your last transaction is still being processed. Please try again in "
                + minutes + (minutes == 1 ? " minute." : " minutes."));
    }

    public static StillProcessingException stillConfirming() {
        return new StillProcessingException(
                "We're still confirming your last transaction. Please try again in a few minutes.");
    }
}