package com.digitalbank.auth.dto;

import com.digitalbank.auth.entity.OtpPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record SendOtpRequest(
        @NotBlank
        @Pattern(regexp = "^([6-9]\\d{9}|[^@\\s]+@[^@\\s]+\\.[^@\\s]+)$",
                message = "Enter a valid 10-digit mobile number or email")
        String destination,

        @NotNull
        OtpPurpose purpose
) {}