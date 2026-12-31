package com.digitalbank.account.dto;

import com.digitalbank.account.entity.MoneyMovement;

import java.math.BigDecimal;

/** The answer to a MovementLookup. The balances are filled only when the money moved. */
public record MovementOutcome(State state, BigDecimal fromBalanceAfter, BigDecimal toBalanceAfter) {

    /** NOT_MOVED is final: the deadline has passed, so this money can never move later. */
    public enum State { MOVED, NOT_MOVED, MAY_STILL_MOVE }

    public static MovementOutcome moved(MoneyMovement movement) {
        return new MovementOutcome(State.MOVED, movement.getFromBalanceAfter(), movement.getToBalanceAfter());
    }

    public static MovementOutcome notMoved(boolean deadlinePassed) {
        return new MovementOutcome(deadlinePassed ? State.NOT_MOVED : State.MAY_STILL_MOVE, null, null);
    }
}