package com.digitalbank.transaction.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/** The app.limits values from application.yml. */
@ConfigurationProperties("app.limits")
public record LimitProperties(Limit deposit, Limit withdrawal, BigDecimal panThreshold) {

    public record Limit(BigDecimal perTransaction, BigDecimal perDay) {
    }
}