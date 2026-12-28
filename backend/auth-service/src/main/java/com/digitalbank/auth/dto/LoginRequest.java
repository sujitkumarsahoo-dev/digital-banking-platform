package com.digitalbank.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank String identifier,   // email or mobile
        @NotBlank String password
) {}