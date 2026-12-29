package com.digitalbank.account.dto;

import com.digitalbank.account.entity.MoneyMovement;
import com.digitalbank.account.entity.MovementType;

import java.math.BigDecimal;

/** For other services only: it holds both balances, so it must never go to a customer as it is. */
public record MovementResult(
        Long movementId,
        MovementType type,
        BigDecimal amount,
        BigDecimal fromBalanceAfter,
        BigDecimal toBalanceAfter,
        boolean repeated          // true = this key was already done, and no money moved this time
) {
    public static MovementResult from(MoneyMovement movement, boolean repeated) {
        return new MovementResult(movement.getId(), movement.getType(), movement.getAmount(),
                movement.getFromBalanceAfter(), movement.getToBalanceAfter(), repeated);
    }
}