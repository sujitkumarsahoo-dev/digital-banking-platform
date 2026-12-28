package com.digitalbank.account.exception;

import org.springframework.http.HttpStatus;

/** Everything that can go wrong while unfreezing an account. */
public class UnfreezeException extends ApiException {

    private UnfreezeException(HttpStatus status, String message) {
        super(status, message);
    }

    public static UnfreezeException notFrozen(String accountNumber) {
        return new UnfreezeException(HttpStatus.CONFLICT, "Account " + accountNumber + " is not frozen.");
    }

    public static UnfreezeException alreadyRequested(String accountNumber) {
        return new UnfreezeException(HttpStatus.CONFLICT,
                "Account " + accountNumber + " already has an open unfreeze request.");
    }

    public static UnfreezeException requestNotFound(Long requestId) {
        return new UnfreezeException(HttpStatus.NOT_FOUND, "Unfreeze request " + requestId + " was not found.");
    }

    public static UnfreezeException alreadyDecided(Long requestId) {
        return new UnfreezeException(HttpStatus.CONFLICT,
                "Unfreeze request " + requestId + " has already been decided.");
    }

    public static UnfreezeException sameAdmin() {
        return new UnfreezeException(HttpStatus.FORBIDDEN, "A different admin must decide this request.");
    }
}