package com.digitalbank.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AadhaarOtpRequest(
        @NotBlank @Pattern(regexp = "^[2-9]\\d{11}$", message = "Aadhaar must be 12 digits")
        String aadhaarNumber
) {}