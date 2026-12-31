package com.digitalbank.account.exception;

import org.springframework.http.HttpStatus;

/** Every reason why a payee can't be saved or found. */
public class PayeeException extends ApiException {

    private PayeeException(HttpStatus status, String message) {
        super(status, message);
    }

    public static PayeeException otherBank() {
        return new PayeeException(HttpStatus.BAD_REQUEST, "Only accounts in our own bank can be added for now.");
    }

    public static PayeeException accountNotFound() {
        return new PayeeException(HttpStatus.NOT_FOUND, "Receiver account not found.");
    }

    public static PayeeException ownAccount() {
        return new PayeeException(HttpStatus.BAD_REQUEST,
                "This is your own account. You can send money to it without adding it.");
    }

    public static PayeeException alreadySaved() {
        return new PayeeException(HttpStatus.CONFLICT, "You have already saved this payee.");
    }

    public static PayeeException payeeNotFound() {
        return new PayeeException(HttpStatus.NOT_FOUND, "Payee not found.");
    }
}