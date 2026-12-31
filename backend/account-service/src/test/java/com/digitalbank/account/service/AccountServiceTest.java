package com.digitalbank.account.service;

import com.digitalbank.account.dto.AccountResponse;
import com.digitalbank.account.dto.OpenAccountRequest;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.AccountType;
import com.digitalbank.account.entity.AreaType;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.entity.PincodeArea;
import com.digitalbank.account.exception.AccountAlreadyExistsException;
import com.digitalbank.account.exception.AccountNotFoundException;
import com.digitalbank.account.exception.KycNotApprovedException;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.PincodeAreaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    private static final Long USER_ID = 2L;
    private static final String PINCODE = "560001";

    @Mock AccountRepository accountRepository;
    @Mock KycApplicationRepository kycRepository;
    @Mock PincodeAreaRepository pincodeRepository;

    @InjectMocks AccountService accountService;

    @Test
    void open_withApprovedKyc_createsActiveAccountWithZeroBalance() {
        kycWithStatus(KycStatus.APPROVED);
        accountCanBeSaved();

        AccountResponse response = accountService.open(USER_ID, new OpenAccountRequest(AccountType.SAVINGS));

        Account saved = savedAccount();
        assertThat(saved.getAccountNumber()).isEqualTo("500100000007").hasSize(12);
        assertThat(saved.getUserId()).isEqualTo(USER_ID);
        assertThat(saved.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(response.balance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void open_takesTheAreaFromTheKycPincode() {
        kycWithStatus(KycStatus.APPROVED);
        accountCanBeSaved();
        PincodeArea bengaluru = new PincodeArea();
        bengaluru.setAreaType(AreaType.URBAN);
        when(pincodeRepository.findById(PINCODE)).thenReturn(Optional.of(bengaluru));

        accountService.open(USER_ID, new OpenAccountRequest(AccountType.SAVINGS));

        assertThat(savedAccount().getAreaType()).isEqualTo(AreaType.URBAN);
    }

    @Test
    void open_withAnUnknownPincode_usesTheLowerMinimumBalance() {
        kycWithStatus(KycStatus.APPROVED);
        accountCanBeSaved();
        when(pincodeRepository.findById(PINCODE)).thenReturn(Optional.empty());

        accountService.open(USER_ID, new OpenAccountRequest(AccountType.SAVINGS));

        assertThat(savedAccount().getAreaType()).isEqualTo(AreaType.RURAL);
    }

    @Test
    void open_withKycStillUnderReview_isRefused() {
        kycWithStatus(KycStatus.SUBMITTED);

        assertThatThrownBy(() -> accountService.open(USER_ID, new OpenAccountRequest(AccountType.SAVINGS)))
                .isInstanceOf(KycNotApprovedException.class);
        verify(accountRepository, never()).save(any());
    }

    @Test
    void open_withRejectedKyc_isRefused() {
        kycWithStatus(KycStatus.REJECTED);

        assertThatThrownBy(() -> accountService.open(USER_ID, new OpenAccountRequest(AccountType.CURRENT)))
                .isInstanceOf(KycNotApprovedException.class);
    }

    @Test
    void open_withNoKycAtAll_isRefused() {
        when(kycRepository.findFirstByUserIdOrderByCreatedAtDesc(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.open(USER_ID, new OpenAccountRequest(AccountType.SAVINGS)))
                .isInstanceOf(KycNotApprovedException.class);
    }

    @Test
    void open_secondAccountOfSameType_isRefused() {
        kycWithStatus(KycStatus.APPROVED);
        when(accountRepository.existsByUserIdAndType(USER_ID, AccountType.SAVINGS)).thenReturn(true);

        assertThatThrownBy(() -> accountService.open(USER_ID, new OpenAccountRequest(AccountType.SAVINGS)))
                .isInstanceOf(AccountAlreadyExistsException.class)
                .hasMessage("You already have a SAVINGS account.");
        verify(accountRepository, never()).save(any());
    }

    @Test
    void getMine_someoneElsesAccount_looksLikeNotFound() {
        when(accountRepository.findByAccountNumberAndUserId("500100000001", USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getMine(USER_ID, "500100000001"))
                .isInstanceOf(AccountNotFoundException.class);
    }

    // ---------- helpers ----------

    private void kycWithStatus(KycStatus status) {
        KycApplication kyc = new KycApplication();
        kyc.setUserId(USER_ID);
        kyc.setStatus(status);
        kyc.setPincode(PINCODE);
        when(kycRepository.findFirstByUserIdOrderByCreatedAtDesc(USER_ID)).thenReturn(Optional.of(kyc));
    }

    private void accountCanBeSaved() {
        when(accountRepository.existsByUserIdAndType(USER_ID, AccountType.SAVINGS)).thenReturn(false);
        when(accountRepository.nextAccountSequence()).thenReturn(7L);
        when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Account savedAccount() {
        ArgumentCaptor<Account> saved = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(saved.capture());
        return saved.getValue();
    }
}