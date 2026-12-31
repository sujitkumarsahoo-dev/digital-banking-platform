package com.digitalbank.transaction.client;

import java.math.BigDecimal;

/** The balances are filled only when the money moved. */
public record OutcomeAnswer(State state, BigDecimal fromBalanceAfter, BigDecimal toBalanceAfter) {

    /** NOT_MOVED is final: this money can never move later. */
    public enum State { MOVED, NOT_MOVED, MAY_STILL_MOVE }
}