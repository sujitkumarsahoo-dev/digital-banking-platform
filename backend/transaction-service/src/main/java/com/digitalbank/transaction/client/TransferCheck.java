package com.digitalbank.transaction.client;

import java.math.BigDecimal;

/** The question we ask account-service. */
public record TransferCheck(String fromAccount, String toAccount, BigDecimal amount) {
}