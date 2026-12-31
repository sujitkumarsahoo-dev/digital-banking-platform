package com.digitalbank.transaction.dto;

import com.digitalbank.transaction.entity.TransactionType;

import java.math.BigDecimal;

/** What the customer asked for. The account that isn't involved is null. */
public record NewTransaction(
        Long userId,
        String idempotencyKey,
        TransactionType type,
        String fromAccount,
        String toAccount,
        BigDecimal amount
) {
    public static NewTransaction deposit(Long userId, String key, String toAccount, BigDecimal amount) {
        return new NewTransaction(userId, key, TransactionType.DEPOSIT, null, toAccount, amount);
    }

    public static NewTransaction withdrawal(Long userId, String key, String fromAccount, BigDecimal amount) {
        return new NewTransaction(userId, key, TransactionType.WITHDRAWAL, fromAccount, null, amount);
    }
}