package com.digitalbank.transaction.client;

import com.digitalbank.transaction.entity.BankTransaction;

import java.time.Instant;

/** Asks account-service what happened to an earlier request. */
public record OutcomeQuestion(String idempotencyKey, Instant deadline, String fromAccount, String toAccount) {

    public static OutcomeQuestion about(BankTransaction transaction) {
        return new OutcomeQuestion(transaction.getReference(), transaction.getDeadline(),
                transaction.getFromAccount(), transaction.getToAccount());
    }
}