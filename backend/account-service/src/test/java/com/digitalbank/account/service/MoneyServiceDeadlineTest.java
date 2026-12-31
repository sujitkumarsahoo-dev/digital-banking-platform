package com.digitalbank.account.service;

import com.digitalbank.account.dto.MoneyCommand;
import com.digitalbank.account.dto.MovementLookup;
import com.digitalbank.account.dto.MovementOutcome;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.MoneyMovement;
import com.digitalbank.account.entity.MovementType;
import com.digitalbank.account.exception.MoneyMovementException;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.MoneyMovementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MoneyServiceDeadlineTest {

    private static final String KEY = "TXN1";
    private static final Long RIYA = 3L;
    private static final String ACCOUNT = "500100000003";
    private static final BigDecimal AMOUNT = new BigDecimal("500.00");
    private static final Instant PASSED = Instant.now().minusSeconds(1);
    private static final Instant NOT_YET = Instant.now().plusSeconds(300);

    @Mock AccountRepository accountRepository;
    @Mock MoneyMovementRepository movementRepository;
    @InjectMocks MoneyService moneyService;

    private Account riya;

    @BeforeEach
    void setUp() {
        riya = new Account();
        riya.setId(1L);
        riya.setAccountNumber(ACCOUNT);
        riya.setUserId(RIYA);
        riya.setBalance(new BigDecimal("5000.00"));
        riya.setStatus(AccountStatus.ACTIVE);
        when(accountRepository.findAllForUpdate(anyCollection())).thenReturn(List.of(riya));
    }

    // ---------- moving ----------

    @Test
    void afterTheDeadline_noMoneyMoves() {
        assertThatThrownBy(() -> moneyService.move(deposit(PASSED)))
                .isInstanceOf(MoneyMovementException.class)
                .hasMessageContaining("took too long");

        assertThat(riya.getBalance()).isEqualByComparingTo("5000");
        verify(movementRepository, never()).save(any());
    }

    @Test
    void beforeTheDeadline_moneyMoves() {
        when(movementRepository.save(any(MoneyMovement.class))).thenAnswer(call -> call.getArgument(0));

        moneyService.move(deposit(NOT_YET));

        assertThat(riya.getBalance()).isEqualByComparingTo("5500");
    }

    @Test
    void alreadyMoved_returnsTheFirstResultEvenAfterTheDeadline() {
        when(movementRepository.findByIdempotencyKey(KEY)).thenReturn(Optional.of(movement()));

        assertThat(moneyService.move(deposit(PASSED)).repeated()).isTrue();
    }

    // ---------- asking what happened ----------

    @Test
    void outcome_moved_returnsTheBalance() {
        when(movementRepository.findByIdempotencyKey(KEY)).thenReturn(Optional.of(movement()));

        MovementOutcome outcome = moneyService.outcome(lookup(PASSED));

        assertThat(outcome.state()).isEqualTo(MovementOutcome.State.MOVED);
        assertThat(outcome.toBalanceAfter()).isEqualByComparingTo("5500");
    }

    @Test
    void outcome_nothingFound_isFinalOnlyAfterTheDeadline() {
        assertThat(moneyService.outcome(lookup(NOT_YET)).state()).isEqualTo(MovementOutcome.State.MAY_STILL_MOVE);
        assertThat(moneyService.outcome(lookup(PASSED)).state()).isEqualTo(MovementOutcome.State.NOT_MOVED);
    }

    @Test
    void outcome_locksBeforeItLooks() {
        moneyService.outcome(lookup(PASSED));

        InOrder order = inOrder(accountRepository, movementRepository);
        order.verify(accountRepository).findAllForUpdate(List.of(ACCOUNT));
        order.verify(movementRepository).findByIdempotencyKey(KEY);
    }

    // ---------- helpers ----------

    private MoneyCommand deposit(Instant deadline) {
        return MoneyCommand.deposit(KEY, RIYA, ACCOUNT, AMOUNT).withDeadline(deadline);
    }

    private MovementLookup lookup(Instant deadline) {
        return new MovementLookup(KEY, deadline, null, ACCOUNT);
    }

    private MoneyMovement movement() {
        MoneyMovement movement = new MoneyMovement();
        movement.setIdempotencyKey(KEY);
        movement.setType(MovementType.DEPOSIT);
        movement.setUserId(RIYA);
        movement.setToAccountId(1L);
        movement.setAmount(AMOUNT);
        movement.setToBalanceAfter(new BigDecimal("5500.00"));
        return movement;
    }
}