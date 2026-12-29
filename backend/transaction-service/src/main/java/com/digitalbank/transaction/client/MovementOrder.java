package com.digitalbank.transaction.client;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionType;

import java.math.BigDecimal;

/** What we send to account-service. Our own reference is the key, so it's unique across all customers. */
public record MovementOrder(
        String idempotencyKey,
        TransactionType type,
        String fromAccount,
        String toAccount,
        BigDecimal amount,
        boolean panRequired
) {
    public static MovementOrder from(BankTransaction transaction) {
        return new MovementOrder(transaction.getReference(), transaction.getType(), transaction.getFromAccount(),
                transaction.getToAccount(), transaction.getAmount(), transaction.isPanRequired());
    }
}