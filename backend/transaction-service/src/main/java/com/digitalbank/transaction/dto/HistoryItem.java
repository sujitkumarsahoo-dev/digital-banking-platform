package com.digitalbank.transaction.dto;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;

/** One row on the history page. */
public record HistoryItem(
        String reference,
        Instant createdAt,
        String description,
        TransactionType type,
        String accountNumber,
        BigDecimal amount,             // minus = money going out
        BigDecimal balanceAfter,       // empty when no money moved, or we don't know yet
        TransactionStatus status,
        String failureReason
) {
    public static HistoryItem from(BankTransaction transaction) {
        boolean deposit = transaction.getType() == TransactionType.DEPOSIT;
        return new HistoryItem(
                transaction.getReference(),
                transaction.getCreatedAt(),
                description(transaction.getType()),
                transaction.getType(),
                deposit ? transaction.getToAccount() : transaction.getFromAccount(),
                deposit ? transaction.getAmount() : transaction.getAmount().negate(),
                deposit ? transaction.getToBalanceAfter() : transaction.getFromBalanceAfter(),
                transaction.getStatus(),
                transaction.getFailureReason());
    }

    private static String description(TransactionType type) {
        return switch (type) {
            case DEPOSIT -> "App deposit";
            case WITHDRAWAL -> "App withdrawal";
            case TRANSFER -> "Transfer";
        };
    }
}