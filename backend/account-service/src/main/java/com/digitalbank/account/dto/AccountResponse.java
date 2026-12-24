package com.digitalbank.account.dto;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.AccountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountResponse(String accountNumber, AccountType type, AccountStatus status,
                              BigDecimal balance, LocalDateTime openedAt) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(account.getAccountNumber(), account.getType(), account.getStatus(),
                account.getBalance(), account.getCreatedAt());
    }
}