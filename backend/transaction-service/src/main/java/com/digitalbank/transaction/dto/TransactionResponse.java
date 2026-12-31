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
            case PENDING -> pendingMessage(transaction);
            case FAILED -> transaction.getFailureReason();
        };
    }

    /** After the deadline we are only waiting for account-service to tell us the result. */
    private static String pendingMessage(BankTransaction transaction) {
        String type = transaction.getType().name().toLowerCase();
        boolean late = transaction.getDeadline() != null && Instant.now().isAfter(transaction.getDeadline());
        return (late ? "We're still confirming your " + type + "." : "Your " + type + " is being processed.")
                + " Please don't send it again. We'll email you the result. Reference: "
                + transaction.getReference() + ".";
    }
}