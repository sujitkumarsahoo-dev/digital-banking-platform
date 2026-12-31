package com.digitalbank.transaction.exception;

/** We got no clear answer, so the money may or may not have moved. */
public class ResultUnknownException extends RuntimeException {

    public ResultUnknownException(Throwable cause) {
        super("No clear answer from account-service", cause);
    }
}