package com.digitalbank.transaction.service;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PendingRecorderTest {

    private static final Instant NOW = Instant.parse("2026-12-31T08:06:00Z");

    private final BankTransactionRepository repository = mock(BankTransactionRepository.class);
    private final PendingRecorder recorder =
            new PendingRecorder(repository, Clock.fixed(NOW, ZoneId.of("Asia/Kolkata")));

    @Test
    void moved_becomesSuccessWithTheBalance() {
        BankTransaction transaction = saved(TransactionType.WITHDRAWAL, TransactionStatus.PENDING);

        assertThat(recorder.succeed(1L, new BigDecimal("4500"), null)).containsSame(transaction);

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(transaction.getFromBalanceAfter()).isEqualByComparingTo("4500");
        assertThat(transaction.getUpdatedAt()).isEqualTo(NOW);
    }

    @ParameterizedTest
    @CsvSource({
            "WITHDRAWAL, Your withdrawal was cancelled. No money was taken. You can try again.",
            "TRANSFER,   Your transfer was cancelled. No money was taken. You can try again.",
            "DEPOSIT,    Your deposit was cancelled. No money was added. You can try again."
    })
    void notMoved_becomesFailedWithAClearReason(TransactionType type, String reason) {
        BankTransaction transaction = saved(type, TransactionStatus.PENDING);

        recorder.cancel(1L);

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(transaction.getFailureReason()).isEqualTo(reason);
    }

    @Test
    void alreadyFinished_neverChanges() {
        BankTransaction transaction = saved(TransactionType.WITHDRAWAL, TransactionStatus.SUCCESS);

        assertThat(recorder.cancel(1L)).isEmpty();

        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(transaction.getFailureReason()).isNull();
    }

    private BankTransaction saved(TransactionType type, TransactionStatus status) {
        BankTransaction transaction = new BankTransaction();
        transaction.setType(type);
        transaction.setStatus(status);
        when(repository.findForUpdate(1L)).thenReturn(Optional.of(transaction));
        return transaction;
    }
}