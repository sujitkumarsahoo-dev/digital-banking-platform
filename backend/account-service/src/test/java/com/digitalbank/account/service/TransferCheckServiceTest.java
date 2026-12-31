package com.digitalbank.account.service;

import com.digitalbank.account.dto.TransferCheckRequest;
import com.digitalbank.account.dto.TransferCheckResult;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.Beneficiary;
import com.digitalbank.account.exception.MoneyMovementException;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.BeneficiaryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferCheckServiceTest {

    private static final Long RIYA = 3L;
    private static final Long AMIT = 2L;
    private static final String FROM = "500100000003";
    private static final String TO = "500100000001";
    private static final TransferCheckRequest REQUEST =
            new TransferCheckRequest(FROM, TO, new BigDecimal("1000"));

    @Mock AccountRepository accountRepository;
    @Mock BeneficiaryRepository beneficiaryRepository;
    @Mock BeneficiaryService beneficiaryService;
    @InjectMocks TransferCheckService service;

    // ---------- who is trusted ----------

    @Test
    void ownAccount_isTrustedAtOnce() {
        sender("5000", AccountStatus.ACTIVE);
        receiverOf(RIYA);

        assertThat(service.check(RIYA, REQUEST).trusted()).isTrue();
    }

    @Test
    void payeeSavedLongAgo_isTrusted() {
        sender("5000", AccountStatus.ACTIVE);
        Account amit = receiverOf(AMIT);
        when(beneficiaryService.maskedNameOf(amit)).thenReturn("A*** P****");
        payeeSaved(Duration.ofMinutes(31));

        TransferCheckResult result = service.check(RIYA, REQUEST);

        assertThat(result.trusted()).isTrue();
        assertThat(result.receiverName()).isEqualTo("A*** P****");
    }

    @Test
    void payeeSavedJustNow_isNotTrustedYet() {
        sender("5000", AccountStatus.ACTIVE);
        receiverOf(AMIT);
        payeeSaved(Duration.ofMinutes(5));

        assertThat(service.check(RIYA, REQUEST).trusted()).isFalse();
    }

    @Test
    void typedAccountNumber_isAllowedButNotTrusted() {
        sender("5000", AccountStatus.ACTIVE);
        receiverOf(AMIT);
        when(beneficiaryRepository.findByUserIdAndAccountNumber(RIYA, TO)).thenReturn(Optional.empty());

        assertThat(service.check(RIYA, REQUEST).trusted()).isFalse();
    }

    // ---------- problems found before the OTP ----------

    @Test
    void frozenSender_isRefused() {
        sender("5000", AccountStatus.FROZEN);

        assertThatThrownBy(() -> service.check(RIYA, REQUEST))
                .isInstanceOf(MoneyMovementException.class)
                .hasMessageContaining("frozen");
    }

    @Test
    void unknownReceiver_isRefused() {
        sender("5000", AccountStatus.ACTIVE);
        when(accountRepository.findByAccountNumber(TO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.check(RIYA, REQUEST)).hasMessage("Receiver account not found.");
    }

    @Test
    void notEnoughMoney_isRefused() {
        sender("1200", AccountStatus.ACTIVE);
        receiverOf(AMIT);

        assertThatThrownBy(() -> service.check(RIYA, REQUEST))
                .hasMessage("Insufficient balance. You can withdraw up to ₹700.");
    }

    // ---------- helpers ----------

    /** RURAL by default, so ₹500 must stay in the account. */
    private void sender(String balance, AccountStatus status) {
        Account account = account(FROM, RIYA, status);
        account.setBalance(new BigDecimal(balance));
        when(accountRepository.findByAccountNumberAndUserId(FROM, RIYA)).thenReturn(Optional.of(account));
    }

    private Account receiverOf(Long userId) {
        Account account = account(TO, userId, AccountStatus.ACTIVE);
        when(accountRepository.findByAccountNumber(TO)).thenReturn(Optional.of(account));
        return account;
    }

    private Account account(String number, Long userId, AccountStatus status) {
        Account account = new Account();
        account.setAccountNumber(number);
        account.setUserId(userId);
        account.setStatus(status);
        return account;
    }

    private void payeeSaved(Duration ago) {
        Beneficiary payee = new Beneficiary();
        payee.setCreatedAt(Instant.now().minus(ago));
        when(beneficiaryRepository.findByUserIdAndAccountNumber(RIYA, TO)).thenReturn(Optional.of(payee));
    }
}