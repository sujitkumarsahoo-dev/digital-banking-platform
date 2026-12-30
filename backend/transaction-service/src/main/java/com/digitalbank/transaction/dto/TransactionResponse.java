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
    /** For the customer who asked for it. */
    public static TransactionResponse from(BankTransaction transaction) {
        boolean deposit = transaction.getType() == TransactionType.DEPOSIT;
        return new TransactionResponse(
                transaction.getReference(),
                transaction.getType(),
                deposit ? transaction.getToAccount() : transaction.getFromAccount(),
                transaction.getAmount(),
                transaction.getStatus(),
                deposit ? transaction.getToBalanceAfter() : transaction.getFromBalanceAfter(),
                message(transaction),
                transaction.getCreatedAt());
    }

    /** For the receiver of a transfer: never the sender's account number or balance. */
    public static TransactionResponse received(BankTransaction transaction) {
        return new TransactionResponse(
                transaction.getReference(),
                transaction.getType(),
                transaction.getToAccount(),
                transaction.getAmount(),
                transaction.getStatus(),
                transaction.getToBalanceAfter(),
                Rupees.format(transaction.getAmount()) + " was received from " + transaction.getSenderName() + ".",
                transaction.getCreatedAt());
    }

    private static String message(BankTransaction transaction) {
        return switch (transaction.getStatus()) {
            case SUCCESS -> Rupees.format(transaction.getAmount()) + switch (transaction.getType()) {
                case DEPOSIT -> " was added to your account.";
                case WITHDRAWAL -> " was withdrawn from your account.";
                case TRANSFER -> " was sent to " + transaction.getReceiverName() + ".";
            };
            case PENDING -> "Your " + transaction.getType().name().toLowerCase()
                    + " is being processed. Please check again in a few minutes.";
            case FAILED -> transaction.getFailureReason();
        };
    }
}