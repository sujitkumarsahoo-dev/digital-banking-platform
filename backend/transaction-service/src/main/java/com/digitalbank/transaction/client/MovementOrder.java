package com.digitalbank.transaction.client;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;

/** What we send to account-service. Our own reference is the key, so it's unique across all customers. */
public record MovementOrder(
        String idempotencyKey,
        TransactionType type,
        String fromAccount,
        String toAccount,
        BigDecimal amount,
        boolean panRequired,
        Instant deadline              // account-service refuses to move the money after this
) {
    public static MovementOrder from(BankTransaction transaction) {
        return new MovementOrder(transaction.getReference(), transaction.getType(), transaction.getFromAccount(),
                transaction.getToAccount(), transaction.getAmount(), transaction.isPanRequired(),
                transaction.getDeadline());
    }
}