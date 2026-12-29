package com.digitalbank.transaction.dto;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.util.Rupees;

import java.math.BigDecimal;
import java.time.Instant;

/** What the customer sees. */
public record TransactionResponse(
        String reference,
        TransactionType type,
        String accountNumber,
        BigDecimal amount,
        TransactionStatus status,
        BigDecimal balanceAfter,
        String message,
        Instant createdAt
) {
    public static TransactionResponse from(BankTransaction transaction) {
        boolean deposit = transaction.getType() == TransactionType.DEPOSIT;
        return new TransactionResponse(
                transaction.getReference(),
                transaction.getType(),
                deposit ? transaction.getToAccount() : transaction.getFromAccount(),
                transaction.getAmount(),
                transaction.getStatus(),
                deposit ? transaction.getToBalanceAfter() : transaction.getFromBalanceAfter(),
                message(transaction, deposit),
                transaction.getCreatedAt());
    }

    private static String message(BankTransaction transaction, boolean deposit) {
        return switch (transaction.getStatus()) {
            case SUCCESS -> Rupees.format(transaction.getAmount())
                    + (deposit ? " was added to your account." : " was withdrawn from your account.");
            case PENDING -> "Your " + (deposit ? "deposit" : "withdrawal")
                    + " is being processed. Please check again in a few minutes.";
            case FAILED -> transaction.getFailureReason();
        };
    }
}