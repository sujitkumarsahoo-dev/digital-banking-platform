package com.digitalbank.account.service;

import com.digitalbank.account.dto.MoneyCommand;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.AreaType;
import com.digitalbank.account.entity.MoneyMovement;
import com.digitalbank.account.exception.MoneyMovementException;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.MoneyMovementRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MoneyServiceMinimumBalanceTest {

    private static final Long RIYA = 3L;
    private static final String RIYA_ACCOUNT = "500100000001";
    private static final String AMIT_ACCOUNT = "500100000002";

    @Mock AccountRepository accountRepository;
    @Mock MoneyMovementRepository movementRepository;
    @Mock KycApplicationRepository kycRepository;
    @InjectMocks MoneyService moneyService;

    @Test
    void rural_canGoDownToFiveHundred() {
        Account riya = account(1L, RIYA_ACCOUNT, RIYA, "1500", AreaType.RURAL);
        when(accountRepository.findAllForUpdate(anyCollection())).thenReturn(List.of(riya));
        when(movementRepository.save(any(MoneyMovement.class))).thenAnswer(call -> call.getArgument(0));

        moneyService.move(withdraw("1000"));

        assertThat(riya.getBalance()).isEqualByComparingTo("500");
    }

    @Test
    void rural_onePaisaMore_isRefused() {
        Account riya = account(1L, RIYA_ACCOUNT, RIYA, "1500", AreaType.RURAL);
        when(accountRepository.findAllForUpdate(anyCollection())).thenReturn(List.of(riya));

        assertThatThrownBy(() -> moneyService.move(withdraw("1000.01")))
                .isInstanceOf(MoneyMovementException.class)
                .hasMessage("Insufficient balance. You can withdraw up to ₹1,000.");
        assertThat(riya.getBalance()).isEqualByComparingTo("1500");
    }

    @Test
    void urban_mustKeepOneThousand() {
        Account riya = account(1L, RIYA_ACCOUNT, RIYA, "1500", AreaType.URBAN);
        when(accountRepository.findAllForUpdate(anyCollection())).thenReturn(List.of(riya));

        assertThatThrownBy(() -> moneyService.move(withdraw("1000")))
                .hasMessage("Insufficient balance. You can withdraw up to ₹500.");
    }

    @Test
    void alreadyBelowTheMinimum_canWithdrawNothing() {
        Account riya = account(1L, RIYA_ACCOUNT, RIYA, "300", AreaType.RURAL);
        when(accountRepository.findAllForUpdate(anyCollection())).thenReturn(List.of(riya));

        assertThatThrownBy(() -> moneyService.move(withdraw("10")))
                .hasMessage("Insufficient balance. You can withdraw up to ₹0.");
    }

    @Test
    void transfer_mustKeepTheMinimumToo() {
        Account riya = account(1L, RIYA_ACCOUNT, RIYA, "1500", AreaType.RURAL);
        Account amit = account(2L, AMIT_ACCOUNT, 2L, "0", AreaType.RURAL);
        when(accountRepository.findAllForUpdate(anyCollection())).thenReturn(List.of(riya, amit));

        assertThatThrownBy(() -> moneyService.move(
                MoneyCommand.transfer("key-1", RIYA, RIYA_ACCOUNT, AMIT_ACCOUNT, new BigDecimal("1200"))))
                .isInstanceOf(MoneyMovementException.class);
        assertThat(amit.getBalance()).isEqualByComparingTo("0");
    }

    private MoneyCommand withdraw(String amount) {
        return MoneyCommand.withdraw("key-1", RIYA, RIYA_ACCOUNT, new BigDecimal(amount));
    }

    private Account account(Long id, String number, Long userId, String balance, AreaType area) {
        Account account = new Account();
        account.setId(id);
        account.setAccountNumber(number);
        account.setUserId(userId);
        account.setBalance(new BigDecimal(balance));
        account.setStatus(AccountStatus.ACTIVE);
        account.setAreaType(area);
        return account;
    }
}