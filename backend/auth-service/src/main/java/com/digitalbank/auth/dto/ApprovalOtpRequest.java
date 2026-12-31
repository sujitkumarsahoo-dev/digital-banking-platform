package com.digitalbank.auth.dto;

import com.digitalbank.auth.entity.OtpPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Sent by our own services. The customer isn't in here: that comes from the customer's own token. */
public record ApprovalOtpRequest(
        @NotNull OtpPurpose purpose,
        @NotBlank @Size(max = 100) String context
) {
}