package com.digitalbank.transaction.dto;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;

import java.math.BigDecimal;
import java.time.Instant;

/** One row on the history page, as seen by one customer. */
public record HistoryItem(
        String reference,
        Instant createdAt,
        String description,
        TransactionType type,
        String accountNumber,          // the viewer's own account
        BigDecimal amount,             // minus = money going out
        BigDecimal balanceAfter,       // empty when no money moved, or we don't know yet
        TransactionStatus status,
        String failureReason
) {
    /** accountNumber = the account the customer filtered by, or empty for all. */
    public static HistoryItem from(BankTransaction transaction, Long viewerId, String accountNumber) {
        boolean received = isReceived(transaction, viewerId, accountNumber);
        boolean moneyIn = received || transaction.getType() == TransactionType.DEPOSIT;
        return new HistoryItem(
                transaction.getReference(),
                transaction.getCreatedAt(),
                description(transaction, received),
                transaction.getType(),
                moneyIn ? transaction.getToAccount() : transaction.getFromAccount(),
                moneyIn ? transaction.getAmount() : transaction.getAmount().negate(),
                moneyIn ? transaction.getToBalanceAfter() : transaction.getFromBalanceAfter(),
                transaction.getStatus(),
                transaction.getFailureReason());
    }

    /**
     * Between two of the customer's own accounts, it's shown as money going out,
     * unless they are looking at the account that received it.
     */
    private static boolean isReceived(BankTransaction transaction, Long viewerId, String accountNumber) {
        if (transaction.getType() != TransactionType.TRANSFER || !viewerId.equals(transaction.getReceiverUserId())) {
            return false;
        }
        boolean ownAccounts = viewerId.equals(transaction.getUserId());
        return !ownAccounts || transaction.getToAccount().equals(accountNumber);
    }

    private static String description(BankTransaction transaction, boolean received) {
        return switch (transaction.getType()) {
            case DEPOSIT -> "App deposit";
            case WITHDRAWAL -> "App withdrawal";
            case TRANSFER -> received
                    ? "Transfer from " + transaction.getSenderName()
                    : "Transfer to " + transaction.getReceiverName();
        };
    }
}