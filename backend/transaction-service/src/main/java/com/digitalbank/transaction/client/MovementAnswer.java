package com.digitalbank.transaction.client;

import java.math.BigDecimal;

/** The part of account-service's answer that we need. */
public record MovementAnswer(BigDecimal fromBalanceAfter, BigDecimal toBalanceAfter) {
}