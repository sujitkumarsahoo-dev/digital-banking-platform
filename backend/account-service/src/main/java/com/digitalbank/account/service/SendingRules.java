package com.digitalbank.account.service;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.exception.MoneyMovementException;

import java.math.BigDecimal;

/** When money may leave an account. Used when a transfer starts, and again when the money really moves. */
final class SendingRules {

    private SendingRules() {
    }

    static void checkStatus(Account from) {
        if (from.getStatus() == AccountStatus.FROZEN) {
            throw MoneyMovementException.frozen();
        }
        if (from.getStatus() == AccountStatus.CLOSED) {
            throw MoneyMovementException.closed();
        }
    }

    /** The minimum balance must stay in the account. */
    static void checkBalance(Account from, BigDecimal amount) {
        BigDecimal available = from.getBalance()
                .subtract(from.getAreaType().getMinimumBalance())
                .max(BigDecimal.ZERO);
        if (available.compareTo(amount) < 0) {
            throw MoneyMovementException.insufficientBalance(available);
        }
    }
}