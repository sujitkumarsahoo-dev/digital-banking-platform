package com.digitalbank.transaction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record StartTransferRequest(
        @NotNull @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String fromAccount,
        @NotNull @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String toAccount,
        @NotNull @DecimalMin(value = "0.01", message = "must be above 0")
        @Digits(integer = 13, fraction = 2, message = "can have at most 2 decimal places") BigDecimal amount
) {
}