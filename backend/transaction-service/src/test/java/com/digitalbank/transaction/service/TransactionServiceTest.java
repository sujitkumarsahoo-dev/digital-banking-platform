package com.digitalbank.transaction.service;

import com.digitalbank.transaction.client.AccountClient;
import com.digitalbank.transaction.client.MovementAnswer;
import com.digitalbank.transaction.dto.NewTransaction;
import com.digitalbank.transaction.dto.StartedTransaction;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.exception.MoneyNotMovedException;
import com.digitalbank.transaction.exception.ResultUnknownException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    private static final NewTransaction REQUEST =
            NewTransaction.deposit(3L, "key-1", "500100000003", new BigDecimal("1000"));

    @Mock TransactionRecorder recorder;
    @Mock AccountClient accountClient;
    @InjectMocks TransactionService service;

    @Test
    void moneyMoved_isSavedAsSuccess() {
        BankTransaction pending = started(TransactionStatus.PENDING, false);
        BankTransaction done = new BankTransaction();
        BigDecimal balance = new BigDecimal("2800");
        when(accountClient.move(pending, "token")).thenReturn(new MovementAnswer(null, balance));
        when(recorder.succeed(1L, null, balance)).thenReturn(done);

        assertThat(service.run(REQUEST, "token")).isSameAs(done);
    }

    @Test
    void refused_isSavedAsFailedWithTheReason() {
        BankTransaction pending = started(TransactionStatus.PENDING, false);
        when(accountClient.move(pending, "token")).thenThrow(new MoneyNotMovedException("PAN is required."));

        service.run(REQUEST, "token");

        verify(recorder).fail(1L, "PAN is required.");
    }

    @Test
    void noAnswer_staysPending() {
        BankTransaction pending = started(TransactionStatus.PENDING, false);
        when(accountClient.move(pending, "token")).thenThrow(new ResultUnknownException(null));

        assertThat(service.run(REQUEST, "token").getStatus()).isEqualTo(TransactionStatus.PENDING);
        verify(recorder, never()).fail(any(), any());
    }

    @Test
    void overTheLimit_neverCallsAccountService() {
        started(TransactionStatus.FAILED, false);

        service.run(REQUEST, "token");

        verifyNoInteractions(accountClient);
    }

    @Test
    void repeatedRequest_neverMovesMoney() {
        started(TransactionStatus.PENDING, true);

        service.run(REQUEST, "token");

        verifyNoInteractions(accountClient);
    }

    private BankTransaction started(TransactionStatus status, boolean repeated) {
        BankTransaction transaction = new BankTransaction();
        transaction.setId(1L);
        transaction.setReference("TXN1");
        transaction.setStatus(status);
        when(recorder.start(REQUEST)).thenReturn(new StartedTransaction(transaction, repeated));
        return transaction;
    }
}