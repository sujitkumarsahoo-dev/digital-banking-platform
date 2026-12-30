package com.digitalbank.transaction.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** No amount or account here on purpose: they are fixed when the transfer is started. */
public record ConfirmTransferRequest(
        @NotBlank @Size(max = 30) String reference,
        @NotNull @Pattern(regexp = "\\d{6}", message = "must be 6 digits") String code
) {
}