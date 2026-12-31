package com.digitalbank.transaction.service;

import com.digitalbank.transaction.config.TransferProperties;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.exception.LimitExceededException;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import com.digitalbank.transaction.util.BankDay;
import com.digitalbank.transaction.util.Rupees;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
public class TransferLimits {

    /** Money that has moved, or may still move, counts towards today's limits. */
    private static final List<TransactionStatus> COUNTED =
            List.of(TransactionStatus.PENDING, TransactionStatus.SUCCESS);

    private final BankTransactionRepository repository;
    private final TransferProperties limits;
    private final Clock clock;

    /** Throws an exception with a message for the customer. */
    public void check(Long userId, BigDecimal amount, boolean trustedReceiver) {
        PendingRules.requireNonePending(repository, userId, clock);
        if (amount.compareTo(limits.perTransaction()) > 0) {
            throw new LimitExceededException(
                    "You can transfer up to " + Rupees.format(limits.perTransaction()) + " at a time.");
        }

        Instant today = BankDay.start(clock);
        BigDecimal left = limits.perDay()
                .subtract(repository.totalSince(userId, TransactionType.TRANSFER, COUNTED, today));
        if (amount.compareTo(left) > 0) {
            throw new LimitExceededException("Your daily transfer limit is " + Rupees.format(limits.perDay())
                    + ". You can still transfer " + atLeastZero(left) + " today.");
        }

        if (!trustedReceiver) {
            BigDecimal leftForNew = limits.newReceiverPerDay()
                    .subtract(repository.totalToNewReceivers(userId, COUNTED, today));
            if (amount.compareTo(leftForNew) > 0) {
                throw new LimitExceededException("You can send up to " + Rupees.format(limits.newReceiverPerDay())
                        + " a day to new receivers. You can still send " + atLeastZero(leftForNew)
                        + " today. To send more, save the payee and wait 30 minutes.");
            }
        }
    }

    private String atLeastZero(BigDecimal amount) {
        return Rupees.format(amount.max(BigDecimal.ZERO));
    }
}