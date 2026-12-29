package com.digitalbank.account.service;

import com.digitalbank.account.dto.MoneyCommand;
import com.digitalbank.account.dto.MovementResult;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.MoneyMovement;
import com.digitalbank.account.entity.MovementType;
import com.digitalbank.account.exception.AccountNotFoundException;
import com.digitalbank.account.exception.MoneyMovementException;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.MoneyMovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MoneyServiceTest {

    private static final String KEY = "key-1";
    private static final Long RIYA = 3L;
    private static final Long AMIT = 2L;
    private static final String RIYA_ACCOUNT = "500100000001";
    private static final String AMIT_ACCOUNT = "500100000002";

    @Mock AccountRepository accountRepository;
    @Mock MoneyMovementRepository movementRepository;
    @InjectMocks MoneyService moneyService;

    // ---------- money moves ----------

    @Test
    void deposit_addsTheMoneyAndKeepsARecord() {
        Account riya = riyaAccount("1000.00", AccountStatus.ACTIVE);
        found(riya);
        saveReturnsTheRecord();

        MovementResult result = moneyService.move(MoneyCommand.deposit(KEY, RIYA, RIYA_ACCOUNT, money("250.50")));

        assertThat(riya.getBalance()).isEqualByComparingTo("1250.50");
        assertThat(result.type()).isEqualTo(MovementType.DEPOSIT);
        assertThat(result.toBalanceAfter()).isEqualByComparingTo("1250.50");
        assertThat(result.fromBalanceAfter()).isNull();
        assertThat(result.repeated()).isFalse();
    }

    @Test
    void withdraw_takesTheMoney() {
        Account riya = riyaAccount("1000.00", AccountStatus.ACTIVE);
        found(riya);
        saveReturnsTheRecord();

        MovementResult result = moneyService.move(MoneyCommand.withdraw(KEY, RIYA, RIYA_ACCOUNT, money("400")));

        assertThat(riya.getBalance()).isEqualByComparingTo("600.00");
        assertThat(result.fromBalanceAfter()).isEqualByComparingTo("600.00");
    }

    @Test
    void transfer_changesBothBalances() {
        Account riya = riyaAccount("1000.00", AccountStatus.ACTIVE);
        Account amit = amitAccount("50.00", AccountStatus.ACTIVE);
        found(riya, amit);
        saveReturnsTheRecord();

        moneyService.move(MoneyCommand.transfer(KEY, RIYA, RIYA_ACCOUNT, AMIT_ACCOUNT, money("300")));

        assertThat(riya.getBalance()).isEqualByComparingTo("700.00");
        assertThat(amit.getBalance()).isEqualByComparingTo("350.00");
    }

    // ---------- exactly once ----------

    @Test
    void sameKeyAgain_returnsTheFirstResultAndMovesNothing() {
        Account riya = riyaAccount("1250.00", AccountStatus.ACTIVE);
        found(riya);
        when(movementRepository.findByIdempotencyKey(KEY)).thenReturn(Optional.of(earlierDeposit("250.00")));

        MovementResult result = moneyService.move(MoneyCommand.deposit(KEY, RIYA, RIYA_ACCOUNT, money("250")));

        assertThat(result.repeated()).isTrue();
        assertThat(result.toBalanceAfter()).isEqualByComparingTo("1250.00");
        assertThat(riya.getBalance()).isEqualByComparingTo("1250.00");
        verify(movementRepository, never()).save(any());
    }

    @Test
    void sameKeyWithAnotherAmount_isRejected() {
        Account riya = riyaAccount("1250.00", AccountStatus.ACTIVE);
        found(riya);
        when(movementRepository.findByIdempotencyKey(KEY)).thenReturn(Optional.of(earlierDeposit("250.00")));

        assertThatThrownBy(() -> moneyService.move(MoneyCommand.deposit(KEY, RIYA, RIYA_ACCOUNT, money("999"))))
                .isInstanceOf(MoneyMovementException.class)
                .hasMessageContaining("already used");
        assertThat(riya.getBalance()).isEqualByComparingTo("1250.00");
    }

    // ---------- rules ----------

    @Test
    void frozenAccount_cannotSend() {
        Account riya = riyaAccount("1000.00", AccountStatus.FROZEN);
        found(riya);

        assertThatThrownBy(() -> moneyService.move(MoneyCommand.withdraw(KEY, RIYA, RIYA_ACCOUNT, money("100"))))
                .isInstanceOf(MoneyMovementException.class)
                .hasMessageContaining("frozen");
        assertThat(riya.getBalance()).isEqualByComparingTo("1000.00");
    }

    @Test
    void frozenAccount_canStillReceive() {
        Account riya = riyaAccount("1000.00", AccountStatus.FROZEN);
        found(riya);
        saveReturnsTheRecord();

        moneyService.move(MoneyCommand.deposit(KEY, RIYA, RIYA_ACCOUNT, money("100")));

        assertThat(riya.getBalance()).isEqualByComparingTo("1100.00");
    }

    @Test
    void closedReceiver_leavesBothBalancesUnchanged() {
        Account riya = riyaAccount("1000.00", AccountStatus.ACTIVE);
        Account amit = amitAccount("50.00", AccountStatus.CLOSED);
        found(riya, amit);

        assertThatThrownBy(() -> moneyService.move(
                MoneyCommand.transfer(KEY, RIYA, RIYA_ACCOUNT, AMIT_ACCOUNT, money("100"))))
                .isInstanceOf(MoneyMovementException.class)
                .hasMessageContaining("closed");
        assertThat(riya.getBalance()).isEqualByComparingTo("1000.00");
        assertThat(amit.getBalance()).isEqualByComparingTo("50.00");
    }

    @Test
    void notEnoughMoney_leavesBothBalancesUnchanged() {
        Account riya = riyaAccount("100.00", AccountStatus.ACTIVE);
        Account amit = amitAccount("50.00", AccountStatus.ACTIVE);
        found(riya, amit);

        assertThatThrownBy(() -> moneyService.move(
                MoneyCommand.transfer(KEY, RIYA, RIYA_ACCOUNT, AMIT_ACCOUNT, money("100.01"))))
                .isInstanceOf(MoneyMovementException.class)
                .hasMessageContaining("Insufficient balance");
        assertThat(riya.getBalance()).isEqualByComparingTo("100.00");
        assertThat(amit.getBalance()).isEqualByComparingTo("50.00");
        verify(movementRepository, never()).save(any());
    }

    @Test
    void someoneElsesAccount_looksLikeNotFound() {
        found(amitAccount("5000.00", AccountStatus.ACTIVE));

        assertThatThrownBy(() -> moneyService.move(MoneyCommand.withdraw(KEY, RIYA, AMIT_ACCOUNT, money("100"))))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void transferToTheSameAccount_isRejected() {
        assertThatThrownBy(() -> moneyService.move(
                MoneyCommand.transfer(KEY, RIYA, RIYA_ACCOUNT, RIYA_ACCOUNT, money("100"))))
                .isInstanceOf(MoneyMovementException.class)
                .hasMessageContaining("two different accounts");
        verifyNoInteractions(accountRepository);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-5", "10.001"})
    void wrongAmount_isRejected(String amount) {
        assertThatThrownBy(() -> moneyService.move(MoneyCommand.deposit(KEY, RIYA, RIYA_ACCOUNT, money(amount))))
                .isInstanceOf(MoneyMovementException.class)
                .hasMessageContaining("Amount must be above 0");
        verifyNoInteractions(accountRepository);
    }

    // ---------- helpers ----------

    private void found(Account... accounts) {
        when(accountRepository.findAllForUpdate(anyCollection())).thenReturn(List.of(accounts));
    }

    private void saveReturnsTheRecord() {
        when(movementRepository.save(any(MoneyMovement.class))).thenAnswer(call -> call.getArgument(0));
    }

    private MoneyMovement earlierDeposit(String amount) {
        MoneyMovement movement = new MoneyMovement();
        movement.setIdempotencyKey(KEY);
        movement.setType(MovementType.DEPOSIT);
        movement.setUserId(RIYA);
        movement.setToAccountId(1L);
        movement.setAmount(money(amount));
        movement.setToBalanceAfter(money("1250.00"));
        return movement;
    }

    private Account riyaAccount(String balance, AccountStatus status) {
        return account(1L, RIYA_ACCOUNT, RIYA, balance, status);
    }

    private Account amitAccount(String balance, AccountStatus status) {
        return account(2L, AMIT_ACCOUNT, AMIT, balance, status);
    }

    private Account account(Long id, String number, Long userId, String balance, AccountStatus status) {
        Account account = new Account();
        account.setId(id);
        account.setAccountNumber(number);
        account.setUserId(userId);
        account.setBalance(money(balance));
        account.setStatus(status);
        return account;
    }

    private BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}