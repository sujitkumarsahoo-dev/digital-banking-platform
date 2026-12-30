package com.digitalbank.account.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

/** Sent by transaction-service before it sends the OTP. */
public record TransferCheckRequest(
        @NotNull @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String fromAccount,
        @NotNull @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String toAccount,
        @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal amount
) {
}