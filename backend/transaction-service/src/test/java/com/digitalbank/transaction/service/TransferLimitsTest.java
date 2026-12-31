package com.digitalbank.transaction.service;

import com.digitalbank.transaction.config.TransferProperties;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.exception.LimitExceededException;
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

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferLimitsTest {

    private static final Long RIYA = 3L;
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-30T08:00:00Z"), ZoneId.of("Asia/Kolkata"));

    @Mock BankTransactionRepository repository;

    private TransferLimits limits;

    @BeforeEach
    void setUp() {
        limits = new TransferLimits(repository,
                new TransferProperties(money("50000"), money("100000"), money("10000"), 5), CLOCK);
    }

    @Test
    void tooMuchAtOnce_isRefused() {
        assertThatThrownBy(() -> limits.check(RIYA, money("50000.01"), true))
                .isInstanceOf(LimitExceededException.class)
                .hasMessage("You can transfer up to ₹50,000 at a time.");
    }

    @Test
    void aboveTheDailyLimit_saysHowMuchIsLeft() {
        sentToday("80000");

        assertThatThrownBy(() -> limits.check(RIYA, money("30000"), true))
                .hasMessage("Your daily transfer limit is ₹1,00,000. You can still transfer ₹20,000 today.");
    }

    @Test
    void trustedReceiver_getsTheFullLimit() {
        sentToday("0");

        assertThatCode(() -> limits.check(RIYA, money("50000"), true)).doesNotThrowAnyException();
        verify(repository, never()).totalToNewReceivers(any(), any(), any());
    }

    @Test
    void newReceiver_canGetExactlyTenThousand() {
        sentToday("0");
        sentToNewReceiversToday("0");

        assertThatCode(() -> limits.check(RIYA, money("10000"), false)).doesNotThrowAnyException();
    }

    @Test
    void newReceivers_shareOneSmallLimit() {
        sentToday("7000");
        sentToNewReceiversToday("7000");

        assertThatThrownBy(() -> limits.check(RIYA, money("4000"), false))
                .isInstanceOf(LimitExceededException.class)
                .hasMessageContaining("up to ₹10,000 a day to new receivers")
                .hasMessageContaining("You can still send ₹3,000 today");
    }

    @Test
    void theDayStartsAtMidnightInIndia() {
        sentToday("0");

        limits.check(RIYA, money("100"), true);

        verify(repository).totalSince(eq(RIYA), eq(TransactionType.TRANSFER), any(),
                eq(Instant.parse("2026-12-29T18:30:00Z")));
    }

    private void sentToday(String amount) {
        when(repository.totalSince(eq(RIYA), eq(TransactionType.TRANSFER), any(), any())).thenReturn(money(amount));
    }

    private void sentToNewReceiversToday(String amount) {
        when(repository.totalToNewReceivers(eq(RIYA), any(), any())).thenReturn(money(amount));
    }

    private BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}