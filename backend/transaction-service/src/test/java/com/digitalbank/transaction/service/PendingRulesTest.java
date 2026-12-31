package com.digitalbank.transaction.service;

import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.exception.StillProcessingException;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PendingRulesTest {

    private static final Long RIYA = 3L;
    private static final Instant NOW = Instant.parse("2026-12-31T08:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneId.of("Asia/Kolkata"));

    private final BankTransactionRepository repository = mock(BankTransactionRepository.class);

    @Test
    void theDeadlineIsFiveMinutesLater() {
        assertThat(PendingRules.deadline(NOW)).isEqualTo(Instant.parse("2026-12-31T08:05:00Z"));
    }

    @Test
    void nothingPending_isFine() {
        when(repository.findFirstByUserIdAndStatusOrderByDeadlineDesc(RIYA, TransactionStatus.PENDING))
                .thenReturn(Optional.empty());

        assertThatCode(() -> PendingRules.requireNonePending(repository, RIYA, CLOCK)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({
            "300, try again in 5 minutes.",
            "121, try again in 3 minutes.",
            "60,  try again in 1 minute.",
            "1,   try again in 1 minute.",
            "0,   try again in a few minutes.",
            "-90, try again in a few minutes."
    })
    void onePending_saysHowLongToWait(long secondsLeft, String message) {
        when(repository.findFirstByUserIdAndStatusOrderByDeadlineDesc(RIYA, TransactionStatus.PENDING))
                .thenReturn(Optional.of(pending(NOW.plusSeconds(secondsLeft))));

        assertThatThrownBy(() -> PendingRules.requireNonePending(repository, RIYA, CLOCK))
                .isInstanceOf(StillProcessingException.class)
                .hasMessageEndingWith(message);
    }

    @Test
    void theMessageOnTheScreen_changesAfterTheDeadline() {
        String early = TransactionResponse.from(pending(Instant.now().plusSeconds(60))).message();
        String late = TransactionResponse.from(pending(Instant.now().minusSeconds(60))).message();

        assertThat(early).startsWith("Your withdrawal is being processed.").contains("don't send it again");
        assertThat(late).startsWith("We're still confirming your withdrawal.").contains("TXN1");
    }

    private BankTransaction pending(Instant deadline) {
        BankTransaction transaction = new BankTransaction();
        transaction.setReference("TXN1");
        transaction.setType(TransactionType.WITHDRAWAL);
        transaction.setStatus(TransactionStatus.PENDING);
        transaction.setDeadline(deadline);
        return transaction;
    }
}