package com.digitalbank.account.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;

@Getter
@RequiredArgsConstructor
public enum AreaType {

    RURAL(new BigDecimal("500")),
    URBAN(new BigDecimal("1000"));

    /** Must stay in the account after a withdrawal or a transfer. */
    private final BigDecimal minimumBalance;
}