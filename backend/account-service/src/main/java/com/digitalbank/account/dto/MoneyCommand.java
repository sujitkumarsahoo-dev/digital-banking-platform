package com.digitalbank.account.dto;

import com.digitalbank.account.entity.MovementType;

import java.math.BigDecimal;

/** One request to move money. The account that isn't involved is null. */
public record MoneyCommand(
        String idempotencyKey,
        Long userId,
        MovementType type,
        String fromAccount,
        String toAccount,
        BigDecimal amount
) {
    public static MoneyCommand deposit(String key, Long userId, String toAccount, BigDecimal amount) {
        return new MoneyCommand(key, userId, MovementType.DEPOSIT, null, toAccount, amount);
    }

    public static MoneyCommand withdraw(String key, Long userId, String fromAccount, BigDecimal amount) {
        return new MoneyCommand(key, userId, MovementType.WITHDRAWAL, fromAccount, null, amount);
    }

    public static MoneyCommand transfer(String key, Long userId, String fromAccount, String toAccount,
                                        BigDecimal amount) {
        return new MoneyCommand(key, userId, MovementType.TRANSFER, fromAccount, toAccount, amount);
    }
}