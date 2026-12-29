package com.digitalbank.transaction.service;

import com.digitalbank.transaction.config.LimitProperties;
import com.digitalbank.transaction.dto.NewTransaction;
import com.digitalbank.transaction.dto.StartedTransaction;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.exception.KeyReusedException;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionRecorderTest {

    private static final Long RIYA = 3L;
    private static final String KEY = "key-1";
    private static final String ACCOUNT = "500100000003";

    /** 8 PM in London on the 29th is already 1:30 AM on the 30th in India. */
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-29T20:00:00Z"), ZoneId.of("Asia/Kolkata"));

    @Mock BankTransactionRepository repository;

    private TransactionRecorder recorder;

    @BeforeEach
    void setUp() {
        LimitProperties limits = new LimitProperties(
                new LimitProperties.Limit(money("100000"), money("200000")), money("50000"));
        recorder = new TransactionRecorder(repository, limits, CLOCK);
    }

    // ---------- limits ----------

    @Test
    void depositWithinTheLimits_isSavedAsPending() {
        alreadyDepositedToday("0");

        BankTransaction saved = start("1000").transaction();

        assertThat(saved.getStatus()).isEqualTo(TransactionStatus.PENDING);
        assertThat(saved.isPanRequired()).isFalse();
        assertThat(saved.getReference()).startsWith("TXN20261230").hasSize(21);
        verify(repository).lockCustomer(RIYA);
    }

    @Test
    void exactlyFiftyThousandInADay_needsNoPan() {
        alreadyDepositedToday("30000");

        assertThat(start("20000").transaction().isPanRequired()).isFalse();
    }

    @Test
    void aboveFiftyThousandInADay_needsPan() {
        alreadyDepositedToday("30000");

        assertThat(start("20000.01").transaction().isPanRequired()).isTrue();
    }

    @Test
    void tooMuchAtOnce_isSavedAsFailed() {
        alreadyDepositedToday("0");

        BankTransaction saved = start("100000.01").transaction();

        assertThat(saved.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(saved.getFailureReason()).isEqualTo("You can deposit up to ₹1,00,000 at a time.");
    }

    @Test
    void aboveTheDailyLimit_saysHowMuchIsLeft() {
        alreadyDepositedToday("150000");

        BankTransaction saved = start("60000").transaction();

        assertThat(saved.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(saved.getFailureReason())
                .isEqualTo("Your daily deposit limit is ₹2,00,000. You can still deposit ₹50,000 today.");
    }

    @Test
    void exactlyTheDailyLimit_isAllowed() {
        alreadyDepositedToday("150000");

        assertThat(start("50000").transaction().getStatus()).isEqualTo(TransactionStatus.PENDING);
    }

    @Test
    void aNewDayStartsAtMidnightInIndia() {
        alreadyDepositedToday("0");

        start("1000");

        verify(repository).totalSince(eq(RIYA), eq(TransactionType.DEPOSIT), any(),
                eq(Instant.parse("2026-12-29T18:30:00Z")));
    }

    // ---------- the same key again ----------

    @Test
    void sameKeyAgain_returnsTheEarlierTransaction() {
        BankTransaction earlier = earlierDeposit("1000", TransactionStatus.SUCCESS);

        StartedTransaction started = start("1000.00");

        assertThat(started.repeated()).isTrue();
        assertThat(started.transaction()).isSameAs(earlier);
        verify(repository, never()).save(any());
    }

    @Test
    void sameKeyWithAnotherAmount_isRejected() {
        earlierDeposit("1000", TransactionStatus.SUCCESS);

        assertThatThrownBy(() -> start("2000")).isInstanceOf(KeyReusedException.class);
        verify(repository, never()).save(any());
    }

    // ---------- finishing ----------

    @Test
    void succeed_savesTheNewBalance() {
        BankTransaction pending = deposit("1000", TransactionStatus.PENDING);
        when(repository.findById(1L)).thenReturn(Optional.of(pending));

        recorder.succeed(1L, null, money("2800"));

        assertThat(pending.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(pending.getToBalanceAfter()).isEqualByComparingTo("2800");
    }

    @Test
    void aFinishedTransaction_neverChanges() {
        BankTransaction done = deposit("1000", TransactionStatus.SUCCESS);
        when(repository.findById(1L)).thenReturn(Optional.of(done));

        recorder.fail(1L, "too late");

        assertThat(done.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(done.getFailureReason()).isNull();
    }

    // ---------- helpers ----------

    private StartedTransaction start(String amount) {
        return recorder.start(NewTransaction.deposit(RIYA, KEY, ACCOUNT, money(amount)));
    }

    private void alreadyDepositedToday(String amount) {
        when(repository.totalSince(any(), any(), any(), any())).thenReturn(money(amount));
        when(repository.save(any(BankTransaction.class))).thenAnswer(call -> call.getArgument(0));
    }

    private BankTransaction earlierDeposit(String amount, TransactionStatus status) {
        BankTransaction earlier = deposit(amount, status);
        when(repository.findByUserIdAndIdempotencyKey(RIYA, KEY)).thenReturn(Optional.of(earlier));
        return earlier;
    }

    private BankTransaction deposit(String amount, TransactionStatus status) {
        BankTransaction transaction = new BankTransaction();
        transaction.setType(TransactionType.DEPOSIT);
        transaction.setToAccount(ACCOUNT);
        transaction.setAmount(money(amount));
        transaction.setStatus(status);
        return transaction;
    }

    private BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}