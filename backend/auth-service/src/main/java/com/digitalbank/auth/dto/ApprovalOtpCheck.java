package com.digitalbank.auth.dto;

import com.digitalbank.auth.entity.OtpPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ApprovalOtpCheck(
        @NotNull OtpPurpose purpose,
        @NotBlank @Size(max = 100) String context,
        @NotNull @Pattern(regexp = "\\d{6}", message = "must be 6 digits") String code
) {
}