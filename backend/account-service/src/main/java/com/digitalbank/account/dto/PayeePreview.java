package com.digitalbank.account.dto;

/** The customer checks this name before entering the code. */
public record PayeePreview(String accountNumber, String name, String message) {
}