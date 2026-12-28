package com.digitalbank.account.dto;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.AccountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** What an admin sees: the account and its owner. */
public record AdminAccountResponse(String accountNumber, String customerId, String customerName, AccountType type,
                                   AccountStatus status, BigDecimal balance, LocalDateTime openedAt) {

    public static AdminAccountResponse from(Account account, String customerName) {
        return new AdminAccountResponse(account.getAccountNumber(), CustomerId.of(account.getUserId()), customerName,
                account.getType(), account.getStatus(), account.getBalance(), account.getCreatedAt());
    }
}