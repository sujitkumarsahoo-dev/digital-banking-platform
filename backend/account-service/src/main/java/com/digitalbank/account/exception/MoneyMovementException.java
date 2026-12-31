package com.digitalbank.account.exception;

import com.digitalbank.account.util.Rupees;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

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

    /** available = what the customer can take out while keeping the minimum balance. */
    public static MoneyMovementException insufficientBalance(BigDecimal available) {
        return new MoneyMovementException(HttpStatus.CONFLICT,
                "Insufficient balance. You can withdraw up to " + Rupees.format(available) + ".");
    }

    public static MoneyMovementException panRequired() {
        return new MoneyMovementException(HttpStatus.CONFLICT,
                "PAN is required for deposits above ₹50,000. Please update your KYC.");
    }

    public static MoneyMovementException tooLate() {
        return new MoneyMovementException(HttpStatus.CONFLICT,
                "This took too long, so it was cancelled. No money has moved. You can try again.");
    }

    public static MoneyMovementException keyReused() {
        return new MoneyMovementException(HttpStatus.CONFLICT,
                "This idempotency key was already used for a different request.");
    }
}