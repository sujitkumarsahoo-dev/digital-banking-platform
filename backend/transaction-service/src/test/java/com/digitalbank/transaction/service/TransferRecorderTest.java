package com.digitalbank.transaction.service;

import com.digitalbank.transaction.dto.StartedTransaction;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.entity.TransferRequest;
import com.digitalbank.transaction.entity.TransferRequestStatus;
import com.digitalbank.transaction.exception.LimitExceededException;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import com.digitalbank.transaction.repository.TransferRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferRecorderTest {

    private static final Long RIYA = 3L;
    private static final Long AMIT = 2L;
    private static final BigDecimal AMOUNT = new BigDecimal("500");

    @Mock TransferRequestRepository requests;
    @Mock BankTransactionRepository transactions;
    @Mock TransferLimits limits;

    private TransferRecorder recorder;
    private TransferRequest request;

    @BeforeEach
    void setUp() {
        recorder = new TransferRecorder(requests, transactions, limits,
                Clock.fixed(Instant.parse("2026-12-30T08:00:00Z"), ZoneId.of("Asia/Kolkata")));

        request = new TransferRequest();
        request.setReference("TXN1");
        request.setUserId(RIYA);
        request.setReceiverUserId(AMIT);
        request.setFromAccount("500100000003");
        request.setToAccount("500100000001");
        request.setSenderName("R*** S*****");
        request.setReceiverName("A*** P****");
        request.setAmount(AMOUNT);
        request.setTrusted(false);
        request.setStatus(TransferRequestStatus.WAITING);
        when(requests.findByReferenceAndUserId("TXN1", RIYA)).thenReturn(Optional.of(request));
    }

    @Test
    void aWaitingRequest_becomesOnePendingTransaction() {
        when(transactions.save(any(BankTransaction.class))).thenAnswer(call -> call.getArgument(0));

        StartedTransaction started = recorder.start("TXN1", RIYA);

        BankTransaction saved = started.transaction();
        assertThat(started.repeated()).isFalse();
        assertThat(saved.getType()).isEqualTo(TransactionType.TRANSFER);
        assertThat(saved.getStatus()).isEqualTo(TransactionStatus.PENDING);
        assertThat(saved.getReference()).isEqualTo("TXN1");
        assertThat(saved.getReceiverUserId()).isEqualTo(AMIT);
        assertThat(saved.isNewReceiver()).isTrue();
        assertThat(request.getStatus()).isEqualTo(TransferRequestStatus.CONFIRMED);

        InOrder order = inOrder(transactions, requests);        // the lock must come before the reading
        order.verify(transactions).lockCustomer(RIYA);
        order.verify(requests).findByReferenceAndUserId("TXN1", RIYA);
    }

    @Test
    void limitUsedUpInTheMeantime_isSavedAsFailed() {
        when(transactions.save(any(BankTransaction.class))).thenAnswer(call -> call.getArgument(0));
        doThrow(new LimitExceededException("limit used up")).when(limits).check(RIYA, AMOUNT, false);

        BankTransaction saved = recorder.start("TXN1", RIYA).transaction();

        assertThat(saved.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(saved.getFailureReason()).isEqualTo("limit used up");
    }

    @Test
    void alreadyConfirmed_returnsTheSameTransaction() {
        request.setStatus(TransferRequestStatus.CONFIRMED);
        BankTransaction first = new BankTransaction();
        when(transactions.findByReferenceAndUserId("TXN1", RIYA)).thenReturn(Optional.of(first));

        StartedTransaction started = recorder.start("TXN1", RIYA);

        assertThat(started.repeated()).isTrue();
        assertThat(started.transaction()).isSameAs(first);
        verify(transactions, never()).save(any());
        verifyNoInteractions(limits);
    }
}