package com.digitalbank.transaction.service;

import com.digitalbank.transaction.client.OutcomeAnswer;
import com.digitalbank.transaction.client.OutcomeClient;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Finds out what happened to transactions that never got a clear answer.
 * Not @Transactional on purpose, because it waits for account-service.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PendingRepairJob {

    /** Younger ones may still be waiting for their normal answer, which takes at most 15 seconds. */
    private static final Duration LEAVE_ALONE = Duration.ofSeconds(20);

    private final BankTransactionRepository repository;
    private final OutcomeClient outcomeClient;
    private final PendingRecorder recorder;
    private final ResultMailer mailer;
    private final Clock clock;

    /** The next round starts only after this one is finished, so two rounds never overlap. */
    @Scheduled(fixedDelayString = "${app.pending.check-every}")
    public void repairAll() {
        repository.findTop50ByStatusAndCreatedAtBeforeOrderByCreatedAt(
                        TransactionStatus.PENDING, Instant.now(clock).minus(LEAVE_ALONE))
                .forEach(this::repair);
    }

    private void repair(BankTransaction pending) {
        try {
            OutcomeAnswer answer = outcomeClient.ask(pending);
            Optional<BankTransaction> finished = switch (answer.state()) {
                case MOVED -> recorder.succeed(pending.getId(), answer.fromBalanceAfter(), answer.toBalanceAfter());
                case NOT_MOVED -> recorder.cancel(pending.getId());
                case MAY_STILL_MOVE -> Optional.empty();
            };
            finished.ifPresent(transaction -> {
                log.info("Repaired {}: {}", transaction.getReference(), transaction.getStatus());
                mailer.send(transaction);
            });
        } catch (RuntimeException ex) {
            // It stays PENDING, and one bad row doesn't stop the others. The next round tries again.
            log.warn("Could not repair {}: {}", pending.getReference(), ex.getMessage());
        }
    }
}