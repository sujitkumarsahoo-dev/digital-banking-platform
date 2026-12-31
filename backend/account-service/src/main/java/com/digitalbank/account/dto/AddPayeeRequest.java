package com.digitalbank.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Step 2: the customer confirms with the code. */
public record AddPayeeRequest(
        @NotNull @Pattern(regexp = "\\d{12}", message = "must be 12 digits") String accountNumber,
        @NotBlank @Size(max = 50) String nickname,
        @NotNull @Pattern(regexp = "\\d{6}", message = "must be 6 digits") String code
) {
}