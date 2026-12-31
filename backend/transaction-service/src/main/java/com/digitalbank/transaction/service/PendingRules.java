package com.digitalbank.transaction.service;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.exception.StillProcessingException;
import com.digitalbank.transaction.repository.BankTransactionRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/** How long a transaction may stay open, and what the customer can't do meanwhile. */
final class PendingRules {

    private static final Duration MAX_TIME = Duration.ofMinutes(5);

    private PendingRules() {
    }

    static Instant deadline(Instant startedAt) {
        return startedAt.plus(MAX_TIME).truncatedTo(ChronoUnit.MILLIS);     // the database keeps exactly the same value
    }

    /** One at a time: a new transaction has to wait until the last one has a result. */
    static void requireNonePending(BankTransactionRepository repository, Long userId, Clock clock) {
        repository.findFirstByUserIdAndStatusOrderByDeadlineDesc(userId, TransactionStatus.PENDING)
                .ifPresent(pending -> {
                    throw stillProcessing(pending, Instant.now(clock));
                });
    }

    private static StillProcessingException stillProcessing(BankTransaction pending, Instant now) {
        long secondsLeft = Duration.between(now, pending.getDeadline()).toSeconds();
        return secondsLeft > 0
                ? StillProcessingException.tryAgainIn((secondsLeft + 59) / 60)       // rounded up
                : StillProcessingException.stillConfirming();
    }
}