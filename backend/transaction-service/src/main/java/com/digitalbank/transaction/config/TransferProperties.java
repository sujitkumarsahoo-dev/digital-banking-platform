package com.digitalbank.transaction.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/** The app.transfer values from application.yml. */
@ConfigurationProperties("app.transfer")
public record TransferProperties(
        BigDecimal perTransaction,
        BigDecimal perDay,
        BigDecimal newReceiverPerDay,
        int codeValidMinutes
) {
}