package com.digitalbank.auth.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank @Size(max = 50)
        @Pattern(regexp = "^[A-Za-z]+$", message = "must contain letters only")
        String firstName,

        @Size(max = 50)
        @Pattern(regexp = "^[A-Za-z]*$", message = "must contain letters only")
        String middleName,

        @NotBlank @Size(max = 50)
        @Pattern(regexp = "^[A-Za-z]+$", message = "must contain letters only")
        String lastName,

        @NotBlank @Email @Size(max = 100)
        String email,

        @NotBlank
        @Pattern(regexp = "^[6-9]\\d{9}$",
                message = "must be a 10-digit Indian mobile number starting with 6, 7, 8 or 9")
        String mobile,

        @NotBlank
        @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,64}$",
                message = "must be 8+ characters with upper and lower case letters, a number and a symbol")
        String password
) {}