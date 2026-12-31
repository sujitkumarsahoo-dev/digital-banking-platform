package com.digitalbank.transaction.service;

import com.digitalbank.transaction.client.OutcomeAnswer;
import com.digitalbank.transaction.client.OutcomeClient;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.exception.RequestRefusedException;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PendingRepairJobTest {

    private static final Instant NOW = Instant.parse("2026-12-31T08:00:00Z");
    private static final BigDecimal BALANCE = new BigDecimal("4500");

    @Mock BankTransactionRepository repository;
    @Mock OutcomeClient outcomeClient;
    @Mock PendingRecorder recorder;
    @Mock ResultMailer mailer;

    private PendingRepairJob job;

    @BeforeEach
    void setUp() {
        job = new PendingRepairJob(repository, outcomeClient, recorder, mailer,
                Clock.fixed(NOW, ZoneId.of("Asia/Kolkata")));
    }

    @Test
    void moneyMoved_isSavedAndEmailed() {
        BankTransaction pending = found(1L);
        when(outcomeClient.ask(pending)).thenReturn(new OutcomeAnswer(OutcomeAnswer.State.MOVED, BALANCE, null));
        when(recorder.succeed(1L, BALANCE, null)).thenReturn(Optional.of(pending));

        job.repairAll();

        verify(mailer).send(pending);
    }

    @Test
    void notMoved_isCancelledAndEmailed() {
        BankTransaction pending = found(1L);
        when(outcomeClient.ask(pending)).thenReturn(answer(OutcomeAnswer.State.NOT_MOVED));
        when(recorder.cancel(1L)).thenReturn(Optional.of(pending));

        job.repairAll();

        verify(mailer).send(pending);
    }

    @Test
    void mayStillMove_changesNothing() {
        BankTransaction pending = found(1L);
        when(outcomeClient.ask(pending)).thenReturn(answer(OutcomeAnswer.State.MAY_STILL_MOVE));

        job.repairAll();

        verifyNoInteractions(recorder, mailer);
    }

    @Test
    void finishedMeanwhile_sendsNoEmail() {
        BankTransaction pending = found(1L);
        when(outcomeClient.ask(pending)).thenReturn(answer(OutcomeAnswer.State.NOT_MOVED));
        when(recorder.cancel(1L)).thenReturn(Optional.empty());

        job.repairAll();

        verifyNoInteractions(mailer);
    }

    @Test
    void noAnswer_leavesItPendingAndStillTriesTheNextOne() {
        BankTransaction first = pending(1L);
        BankTransaction second = pending(2L);
        found(first, second);
        when(outcomeClient.ask(first)).thenThrow(RequestRefusedException.unavailable());
        when(outcomeClient.ask(second)).thenReturn(answer(OutcomeAnswer.State.NOT_MOVED));
        when(recorder.cancel(2L)).thenReturn(Optional.of(second));

        job.repairAll();

        verify(recorder).cancel(2L);
        verify(mailer).send(second);
    }

    // ---------- helpers ----------

    private BankTransaction found(Long id) {
        BankTransaction transaction = pending(id);
        found(transaction);
        return transaction;
    }

    /** Also checks that the job leaves transactions of the last 20 seconds alone. */
    private void found(BankTransaction... transactions) {
        when(repository.findTop50ByStatusAndCreatedAtBeforeOrderByCreatedAt(
                TransactionStatus.PENDING, NOW.minusSeconds(20))).thenReturn(List.of(transactions));
    }

    private BankTransaction pending(Long id) {
        BankTransaction transaction = new BankTransaction();
        transaction.setId(id);
        transaction.setReference("TXN" + id);
        transaction.setStatus(TransactionStatus.PENDING);
        return transaction;
    }

    private OutcomeAnswer answer(OutcomeAnswer.State state) {
        return new OutcomeAnswer(state, null, null);
    }
}