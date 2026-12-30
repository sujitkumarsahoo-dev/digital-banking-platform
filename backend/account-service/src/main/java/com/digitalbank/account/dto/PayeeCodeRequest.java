package com.digitalbank.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Step 1: the customer types an account number and gets a code. */
public record PayeeCodeRequest(
        @NotNull @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String accountNumber,
        @NotBlank String ifsc
) {
}