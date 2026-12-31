package com.digitalbank.transaction.service;

import com.digitalbank.transaction.config.LimitProperties;
import com.digitalbank.transaction.dto.NewTransaction;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.exception.StillProcessingException;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** One transaction at a time, and what we save for the repair job. */
@ExtendWith(MockitoExtension.class)
class TransactionRecorderPendingTest {

    private static final Long RIYA = 3L;
    private static final String ACCOUNT = "500100000003";
    private static final BigDecimal AMOUNT = new BigDecimal("500");
    private static final Instant NOW = Instant.parse("2026-12-31T08:00:00Z");

    @Mock BankTransactionRepository repository;

    private TransactionRecorder recorder;

    @BeforeEach
    void setUp() {
        LimitProperties.Limit limit = new LimitProperties.Limit(new BigDecimal("50000"), new BigDecimal("100000"));
        recorder = new TransactionRecorder(repository, new LimitProperties(limit, limit, new BigDecimal("50000")),
                Clock.fixed(NOW, ZoneId.of("Asia/Kolkata")));
    }

    @AfterEach
    void logOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void anotherOneIsPending_savesNothing() {
        when(repository.findFirstByUserIdAndStatusOrderByDeadlineDesc(RIYA, TransactionStatus.PENDING))
                .thenReturn(Optional.of(pending()));

        assertThatThrownBy(() -> withdraw("new-key"))
                .isInstanceOf(StillProcessingException.class)
                .hasMessageContaining("3 minutes");
        verify(repository, never()).save(any());
    }

    @Test
    void theSameKeyAgain_stillShowsThePendingOne() {
        BankTransaction pending = pending();
        when(repository.findByUserIdAndIdempotencyKey(RIYA, "key-1")).thenReturn(Optional.of(pending));

        assertThat(withdraw("key-1")).isSameAs(pending);
    }

    @Test
    void aNewTransaction_getsADeadlineAndTheEmailFromTheToken() {
        logIn("riya@example.com");
        when(repository.totalSince(any(), any(), any(), any())).thenReturn(BigDecimal.ZERO);
        when(repository.save(any(BankTransaction.class))).thenAnswer(call -> call.getArgument(0));

        BankTransaction saved = withdraw("key-1");

        assertThat(saved.getDeadline()).isEqualTo(NOW.plusSeconds(300));
        assertThat(saved.getCustomerEmail()).isEqualTo("riya@example.com");
    }

    // ---------- helpers ----------

    private BankTransaction withdraw(String key) {
        return recorder.start(NewTransaction.withdrawal(RIYA, key, ACCOUNT, AMOUNT)).transaction();
    }

    private BankTransaction pending() {
        BankTransaction transaction = new BankTransaction();
        transaction.setType(TransactionType.WITHDRAWAL);
        transaction.setFromAccount(ACCOUNT);
        transaction.setAmount(AMOUNT);
        transaction.setStatus(TransactionStatus.PENDING);
        transaction.setDeadline(NOW.plusSeconds(180));
        return transaction;
    }

    private void logIn(String email) {
        Jwt token = Jwt.withTokenValue("token").header("alg", "HS256").subject("3").claim("email", email).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(token));
    }
}