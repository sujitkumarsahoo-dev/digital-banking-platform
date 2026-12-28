package com.digitalbank.account.dto;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.AccountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** What the customer sees. message is filled only when the account is frozen. */
public record AccountResponse(String accountNumber, AccountType type, AccountStatus status, String message,
                              BigDecimal balance, LocalDateTime openedAt) {

    private static final String FROZEN_MESSAGE =
            "Outgoing payments from your account are on hold. Please visit a branch.";

    public static AccountResponse from(Account account) {
        String message = account.getStatus() == AccountStatus.FROZEN ? FROZEN_MESSAGE : null;
        return new AccountResponse(account.getAccountNumber(), account.getType(), account.getStatus(), message,
                account.getBalance(), account.getCreatedAt());
    }
}