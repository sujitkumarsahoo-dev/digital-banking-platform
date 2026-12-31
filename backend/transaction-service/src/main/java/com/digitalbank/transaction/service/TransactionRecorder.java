package com.digitalbank.transaction.service;

import com.digitalbank.transaction.config.LimitProperties;
import com.digitalbank.transaction.dto.NewTransaction;
import com.digitalbank.transaction.dto.StartedTransaction;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.exception.KeyReusedException;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import com.digitalbank.transaction.util.Rupees;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Saves every step of a transaction. Each method is one short database transaction,
 * so no lock is held while we wait for account-service to answer.
 */
@Service
@RequiredArgsConstructor
public class TransactionRecorder {

    /** Money that has moved, or may still move, counts towards today's limit. */
    private static final List<TransactionStatus> COUNTED =
            List.of(TransactionStatus.PENDING, TransactionStatus.SUCCESS);

    /** No 0/O or 1/I, so a customer can read a reference out loud without mistakes. */
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final BankTransactionRepository repository;
    private final LimitProperties limits;
    private final Clock clock;

    /** Saves the request as PENDING, or as FAILED if it breaks a limit. No money has moved yet. */
    @Transactional
    public StartedTransaction start(NewTransaction request) {
        repository.lockCustomer(request.userId());

        Optional<BankTransaction> earlier =
                repository.findByUserIdAndIdempotencyKey(request.userId(), request.idempotencyKey());
        if (earlier.isPresent()) {
            if (!isSameRequest(earlier.get(), request)) {
                throw new KeyReusedException();
            }
            return new StartedTransaction(earlier.get(), true);
        }

        PendingRules.requireNonePending(repository, request.userId(), clock);

        BigDecimal today = repository.totalSince(request.userId(), request.type(), COUNTED, startOfToday());
        String problem = limitProblem(request.type(), request.amount(), today);

        BankTransaction transaction = create(request);
        transaction.setStatus(problem == null ? TransactionStatus.PENDING : TransactionStatus.FAILED);
        transaction.setFailureReason(problem);
        transaction.setPanRequired(request.type() == TransactionType.DEPOSIT
                && today.add(request.amount()).compareTo(limits.panThreshold()) > 0);
        return new StartedTransaction(repository.save(transaction), false);
    }

    @Transactional
    public BankTransaction succeed(Long id, BigDecimal fromBalanceAfter, BigDecimal toBalanceAfter) {
        return finish(id, transaction -> {
            transaction.setStatus(TransactionStatus.SUCCESS);
            transaction.setFromBalanceAfter(fromBalanceAfter);
            transaction.setToBalanceAfter(toBalanceAfter);
        });
    }

    @Transactional
    public BankTransaction fail(Long id, String reason) {
        return finish(id, transaction -> {
            transaction.setStatus(TransactionStatus.FAILED);
            transaction.setFailureReason(reason);
        });
    }

    // ---------- private helpers ----------

    /** Only a PENDING transaction can change. A finished one stays as it is. */
    private BankTransaction finish(Long id, Consumer<BankTransaction> change) {
        BankTransaction transaction = repository.findById(id).orElseThrow();
        if (transaction.getStatus() == TransactionStatus.PENDING) {
            change.accept(transaction);
            transaction.setUpdatedAt(Instant.now(clock));
        }
        return transaction;
    }

    /** Returns the message for the customer, or null when everything is within the limits. */
    private String limitProblem(TransactionType type, BigDecimal amount, BigDecimal today) {
        return switch (type) {
            case DEPOSIT -> limitProblem(limits.deposit(), "deposit", "deposit", amount, today);
            case WITHDRAWAL -> limitProblem(limits.withdrawal(), "withdraw", "withdrawal", amount, today);
            case TRANSFER -> throw new UnsupportedOperationException("TransferRecorder saves transfers");
        };
    }

    /** verb and noun are only for the message: "you can withdraw", "your withdrawal limit". */
    private String limitProblem(LimitProperties.Limit limit, String verb, String noun,
                                BigDecimal amount, BigDecimal today) {
        if (amount.compareTo(limit.perTransaction()) > 0) {
            return "You can " + verb + " up to " + Rupees.format(limit.perTransaction()) + " at a time.";
        }
        if (today.add(amount).compareTo(limit.perDay()) > 0) {
            BigDecimal left = limit.perDay().subtract(today).max(BigDecimal.ZERO);
            return "Your daily " + noun + " limit is " + Rupees.format(limit.perDay())
                    + ". You can still " + verb + " " + Rupees.format(left) + " today.";
        }
        return null;
    }

    private Instant startOfToday() {
        return LocalDate.now(clock).atStartOfDay(clock.getZone()).toInstant();
    }

    private BankTransaction create(NewTransaction request) {
        Instant now = Instant.now(clock);
        BankTransaction transaction = new BankTransaction();
        transaction.setReference(newReference());
        transaction.setUserId(request.userId());
        transaction.setIdempotencyKey(request.idempotencyKey());
        transaction.setType(request.type());
        transaction.setFromAccount(request.fromAccount());
        transaction.setToAccount(request.toAccount());
        transaction.setAmount(request.amount());
        transaction.setCustomerEmail(LoggedInCustomer.email());
        transaction.setDeadline(PendingRules.deadline(now));
        transaction.setCreatedAt(now);
        transaction.setUpdatedAt(now);
        return transaction;
    }

    /** Such as TXN20261229K7M2QX9RTB. */
    private String newReference() {
        StringBuilder reference = new StringBuilder("TXN")
                .append(LocalDate.now(clock).format(DateTimeFormatter.BASIC_ISO_DATE));
        for (int i = 0; i < 10; i++) {
            reference.append(LETTERS.charAt(RANDOM.nextInt(LETTERS.length())));
        }
        return reference.toString();
    }

    private boolean isSameRequest(BankTransaction earlier, NewTransaction request) {
        return earlier.getType() == request.type()
                && earlier.getAmount().compareTo(request.amount()) == 0
                && Objects.equals(earlier.getFromAccount(), request.fromAccount())
                && Objects.equals(earlier.getToAccount(), request.toAccount());
    }
}