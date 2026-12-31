package com.digitalbank.account.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/** "Did this money move?" The accounts are needed because we lock them before we look. */
public record MovementLookup(
        @NotBlank String idempotencyKey,
        @NotNull Instant deadline,
        String fromAccount,
        String toAccount
) {
    @AssertTrue(message = "Send fromAccount, toAccount or both.")
    public boolean isAccountGiven() {
        return fromAccount != null || toAccount != null;
    }
}