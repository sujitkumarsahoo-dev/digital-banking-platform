package com.digitalbank.transaction.service;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.function.Consumer;

/** Saves what the repair job found out. Returns empty when the transaction already had a result. */
@Service
@RequiredArgsConstructor
public class PendingRecorder {

    private final BankTransactionRepository repository;
    private final Clock clock;

    @Transactional
    public Optional<BankTransaction> succeed(Long id, BigDecimal fromBalanceAfter, BigDecimal toBalanceAfter) {
        return finish(id, transaction -> {
            transaction.setStatus(TransactionStatus.SUCCESS);
            transaction.setFromBalanceAfter(fromBalanceAfter);
            transaction.setToBalanceAfter(toBalanceAfter);
        });
    }

    @Transactional
    public Optional<BankTransaction> cancel(Long id) {
        return finish(id, transaction -> {
            transaction.setStatus(TransactionStatus.FAILED);
            transaction.setFailureReason("Your " + transaction.getType().name().toLowerCase()
                    + " was cancelled. No money was "
                    + (transaction.getType() == TransactionType.DEPOSIT ? "added" : "taken")
                    + ". You can try again.");
        });
    }

    /** The row is locked, so two running copies of this service can't both finish it and send two emails. */
    private Optional<BankTransaction> finish(Long id, Consumer<BankTransaction> change) {
        BankTransaction transaction = repository.findForUpdate(id).orElseThrow();
        if (transaction.getStatus() != TransactionStatus.PENDING) {
            return Optional.empty();
        }
        change.accept(transaction);
        transaction.setUpdatedAt(Instant.now(clock));
        return Optional.of(transaction);
    }
}