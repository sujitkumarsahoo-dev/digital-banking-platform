package com.digitalbank.account.service;

import com.digitalbank.account.dto.MoneyCommand;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.entity.MoneyMovement;
import com.digitalbank.account.exception.MoneyMovementException;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.MoneyMovementRepository;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MoneyServicePanTest {

    private static final Long RIYA = 3L;
    private static final String ACCOUNT = "500100000001";
    private static final BigDecimal AMOUNT = new BigDecimal("60000");

    @Mock AccountRepository accountRepository;
    @Mock MoneyMovementRepository movementRepository;
    @Mock KycApplicationRepository kycRepository;
    @InjectMocks MoneyService moneyService;

    private Account riya;

    @BeforeEach
    void setUp() {
        riya = new Account();
        riya.setId(1L);
        riya.setAccountNumber(ACCOUNT);
        riya.setUserId(RIYA);
        riya.setBalance(new BigDecimal("1000.00"));
        riya.setStatus(AccountStatus.ACTIVE);
        when(accountRepository.findAllForUpdate(anyCollection())).thenReturn(List.of(riya));
    }

    @Test
    void panNeededButMissing_refusesTheDeposit() {
        kycHasPan(null);

        assertThatThrownBy(() -> moneyService.move(MoneyCommand.depositWithPan("key-1", RIYA, ACCOUNT, AMOUNT)))
                .isInstanceOf(MoneyMovementException.class)
                .hasMessageContaining("PAN is required");
        assertThat(riya.getBalance()).isEqualByComparingTo("1000.00");
        verify(movementRepository, never()).save(any());
    }

    @Test
    void panNeededAndOnFile_addsTheMoney() {
        kycHasPan("ABCPE1234F");
        when(movementRepository.save(any(MoneyMovement.class))).thenAnswer(call -> call.getArgument(0));

        moneyService.move(MoneyCommand.depositWithPan("key-1", RIYA, ACCOUNT, AMOUNT));

        assertThat(riya.getBalance()).isEqualByComparingTo("61000.00");
    }

    @Test
    void panNotNeeded_neverLooksAtTheKyc() {
        when(movementRepository.save(any(MoneyMovement.class))).thenAnswer(call -> call.getArgument(0));

        moneyService.move(MoneyCommand.deposit("key-1", RIYA, ACCOUNT, new BigDecimal("100")));

        verifyNoInteractions(kycRepository);
    }

    private void kycHasPan(String pan) {
        KycApplication kyc = new KycApplication();
        kyc.setPan(pan);
        when(kycRepository.findByUserIdInAndStatus(List.of(RIYA), KycStatus.APPROVED)).thenReturn(List.of(kyc));
    }
}