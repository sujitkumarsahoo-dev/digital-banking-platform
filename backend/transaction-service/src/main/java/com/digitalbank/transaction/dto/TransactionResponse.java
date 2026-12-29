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
    public static TransactionResponse fromDeposit(BankTransaction transaction) {
        String message = switch (transaction.getStatus()) {
            case SUCCESS -> Rupees.format(transaction.getAmount()) + " was added to your account.";
            case PENDING -> "Your deposit is being processed. Please check again in a few minutes.";
            case FAILED -> transaction.getFailureReason();
        };
        return new TransactionResponse(transaction.getReference(), transaction.getType(), transaction.getToAccount(),
                transaction.getAmount(), transaction.getStatus(), transaction.getToBalanceAfter(), message,
                transaction.getCreatedAt());
    }
}