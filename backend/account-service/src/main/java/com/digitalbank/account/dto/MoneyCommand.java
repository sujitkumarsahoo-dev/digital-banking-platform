package com.digitalbank.account.dto;

import com.digitalbank.account.entity.MovementType;

import java.math.BigDecimal;
import java.time.Instant;

/** One request to move money. The account that isn't involved is null. */
public record MoneyCommand(
        String idempotencyKey,
        Long userId,
        MovementType type,
        String fromAccount,
        String toAccount,
        BigDecimal amount,
        boolean panRequired,         // true = refuse this deposit if the customer has no PAN on file
        Instant deadline             // from this moment on, the money may not move any more
) {
    public static MoneyCommand deposit(String key, Long userId, String toAccount, BigDecimal amount) {
        return new MoneyCommand(key, userId, MovementType.DEPOSIT, null, toAccount, amount, false, null);
    }

    public static MoneyCommand depositWithPan(String key, Long userId, String toAccount, BigDecimal amount) {
        return new MoneyCommand(key, userId, MovementType.DEPOSIT, null, toAccount, amount, true, null);
    }

    public static MoneyCommand withdraw(String key, Long userId, String fromAccount, BigDecimal amount) {
        return new MoneyCommand(key, userId, MovementType.WITHDRAWAL, fromAccount, null, amount, false, null);
    }

    public static MoneyCommand transfer(String key, Long userId, String fromAccount, String toAccount,
                                        BigDecimal amount) {
        return new MoneyCommand(key, userId, MovementType.TRANSFER, fromAccount, toAccount, amount, false, null);
    }

    public MoneyCommand withDeadline(Instant newDeadline) {
        return new MoneyCommand(idempotencyKey, userId, type, fromAccount, toAccount, amount, panRequired, newDeadline);
    }
}