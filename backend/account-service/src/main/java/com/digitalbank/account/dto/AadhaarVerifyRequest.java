package com.digitalbank.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AadhaarVerifyRequest(
        @NotBlank @Pattern(regexp = "^[2-9]\\d{11}$", message = "Aadhaar must be 12 digits")
        String aadhaarNumber,

        @NotBlank @Pattern(regexp = "^\\d{6}$", message = "Code must be 6 digits")
        String code
) {}