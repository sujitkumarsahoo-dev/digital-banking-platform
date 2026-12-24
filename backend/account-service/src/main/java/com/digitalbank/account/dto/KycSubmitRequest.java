package com.digitalbank.account.dto;

import com.digitalbank.account.entity.IncomeSource;
import com.digitalbank.account.entity.MaritalStatus;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record KycSubmitRequest(
        @NotNull @Past
        LocalDate dateOfBirth,

        @NotBlank @Pattern(regexp = "^[A-Za-z ]{2,100}$", message = "Letters and spaces only")
        String fatherName,

        @NotBlank @Pattern(regexp = "^[A-Za-z ]{2,100}$", message = "Letters and spaces only")
        String motherName,

        @NotBlank @Size(max = 200)
        String addressLine,

        @NotBlank @Pattern(regexp = "^[1-9]\\d{5}$", message = "Pincode must be 6 digits")
        String pincode,

        @NotBlank @Pattern(regexp = "^[A-Za-z ]{2,60}$", message = "Letters and spaces only")
        String city,

        @NotBlank @Pattern(regexp = "^[A-Za-z ]{2,60}$", message = "Letters and spaces only")
        String state,

        @NotBlank @Pattern(regexp = "^[2-9]\\d{11}$", message = "Aadhaar must be 12 digits")
        String aadhaarNumber,

        @Pattern(regexp = "^$|^[A-Za-z]{5}\\d{4}[A-Za-z]$", message = "PAN format is ABCDE1234F")
        String pan,

        @NotNull
        MaritalStatus maritalStatus,

        @NotNull
        Boolean pep,

        @NotNull
        IncomeSource incomeSource
) {}