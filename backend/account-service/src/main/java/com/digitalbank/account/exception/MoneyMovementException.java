package com.digitalbank.account.exception;

import org.springframework.http.HttpStatus;

/** Every reason why money can't be moved. */
public class MoneyMovementException extends ApiException {

    private MoneyMovementException(HttpStatus status, String message) {
        super(status, message);
    }

    public static MoneyMovementException invalidAmount() {
        return new MoneyMovementException(HttpStatus.BAD_REQUEST,
                "Amount must be above 0, with at most 2 decimal places.");
    }

    public static MoneyMovementException sameAccount() {
        return new MoneyMovementException(HttpStatus.BAD_REQUEST, "Choose two different accounts.");
    }

    public static MoneyMovementException receiverNotFound() {
        return new MoneyMovementException(HttpStatus.NOT_FOUND, "Receiver account not found.");
    }

    public static MoneyMovementException frozen() {
        return new MoneyMovementException(HttpStatus.CONFLICT, "Your account is frozen. Please visit a branch.");
    }

    public static MoneyMovementException closed() {
        return new MoneyMovementException(HttpStatus.CONFLICT, "This account is closed.");
    }

    public static MoneyMovementException insufficientBalance() {
        return new MoneyMovementException(HttpStatus.CONFLICT, "Insufficient balance.");
    }

    public static MoneyMovementException panRequired() {
        return new MoneyMovementException(HttpStatus.CONFLICT,
                "PAN is required for deposits above ₹50,000. Please update your KYC.");
    }

    public static MoneyMovementException keyReused() {
        return new MoneyMovementException(HttpStatus.CONFLICT,
                "This idempotency key was already used for a different request.");
    }
}