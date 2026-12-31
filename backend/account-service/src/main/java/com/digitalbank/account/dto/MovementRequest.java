package com.digitalbank.account.dto;

import com.digitalbank.account.entity.MovementType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

/** Sent by transaction-service. The customer isn't in here: that comes from the customer's own token. */
public record MovementRequest(
        @NotBlank @Size(max = 64) String idempotencyKey,
        @NotNull MovementType type,
        @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String fromAccount,
        @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String toAccount,
        @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal amount,
        Boolean panRequired,         // may be left out, which means false
        @NotNull Instant deadline    // after this moment the money must not move
) {
    @AssertTrue(message = "A deposit needs toAccount, a withdrawal needs fromAccount, a transfer needs both.")
    public boolean isAccountsMatchingType() {
        if (type == null) {
            return true;                 // @NotNull already reports this
        }
        boolean hasFrom = fromAccount != null;
        boolean hasTo = toAccount != null;
        return switch (type) {
            case DEPOSIT -> !hasFrom && hasTo;
            case WITHDRAWAL -> hasFrom && !hasTo;
            case TRANSFER -> hasFrom && hasTo;
        };
    }

    public MoneyCommand toCommand(Long customerId) {
        return new MoneyCommand(idempotencyKey, customerId, type, fromAccount, toAccount, amount,
                Boolean.TRUE.equals(panRequired), deadline);
    }
}