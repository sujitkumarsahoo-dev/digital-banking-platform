package com.digitalbank.account.service;

import com.digitalbank.account.dto.AdminAccountResponse;
import com.digitalbank.account.dto.FreezeRequest;
import com.digitalbank.account.dto.PageResponse;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountFreeze;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.AdminAction;
import com.digitalbank.account.entity.AdminAuditLog;
import com.digitalbank.account.entity.FreezeReason;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.exception.AccountNotActiveException;
import com.digitalbank.account.exception.AccountNotFoundException;
import com.digitalbank.account.exception.CommentRequiredException;
import com.digitalbank.account.repository.AccountFreezeRepository;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.AdminAuditLogRepository;
import com.digitalbank.account.repository.KycApplicationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAccountServiceTest {

    private static final String NUMBER = "500100000003";
    private static final Long ADMIN_ID = 6L;
    private static final String ADMIN_NAME = "Test Admin";

    @Mock AccountRepository accountRepository;
    @Mock AccountFreezeRepository freezeRepository;
    @Mock AdminAuditLogRepository auditRepository;
    @Mock KycApplicationRepository kycRepository;

    @InjectMocks AdminAccountService adminAccountService;

    private Account account(AccountStatus status) {
        Account account = new Account();
        account.setId(1L);
        account.setUserId(3L);
        account.setAccountNumber(NUMBER);
        account.setStatus(status);
        return account;
    }

    @Test
    void list_showsTheOwnersName() {
        KycApplication kyc = new KycApplication();
        kyc.setUserId(3L);
        kyc.setCustomerName("Riya Sharma");
        when(accountRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(account(AccountStatus.ACTIVE))));
        when(kycRepository.findByUserIdInAndStatus(List.of(3L), KycStatus.APPROVED)).thenReturn(List.of(kyc));

        PageResponse<AdminAccountResponse> page = adminAccountService.list(0, 20);

        assertThat(page.totalItems()).isEqualTo(1);
        assertThat(page.items()).extracting(AdminAccountResponse::customerName).containsExactly("Riya Sharma");
    }

    @Test
    void list_limitsThePageSize() {
        when(accountRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        assertThat(adminAccountService.list(-1, 5000).size()).isEqualTo(100);
    }

    @Test
    void freeze_changesStatus_andRecordsWhoAndWhy() {
        Account account = account(AccountStatus.ACTIVE);
        when(accountRepository.findByAccountNumber(NUMBER)).thenReturn(Optional.of(account));

        adminAccountService.freeze(NUMBER, ADMIN_ID, ADMIN_NAME, new FreezeRequest(FreezeReason.KYC_ISSUE, null));

        assertThat(account.getStatus()).isEqualTo(AccountStatus.FROZEN);

        ArgumentCaptor<AccountFreeze> freeze = ArgumentCaptor.forClass(AccountFreeze.class);
        verify(freezeRepository).save(freeze.capture());
        assertThat(freeze.getValue().getReason()).isEqualTo(FreezeReason.KYC_ISSUE);
        assertThat(freeze.getValue().getFrozenBy()).isEqualTo(ADMIN_ID);

        ArgumentCaptor<AdminAuditLog> audit = ArgumentCaptor.forClass(AdminAuditLog.class);
        verify(auditRepository).save(audit.capture());
        assertThat(audit.getValue().getAction()).isEqualTo(AdminAction.ACCOUNT_FROZEN);
        assertThat(audit.getValue().getTarget()).isEqualTo(NUMBER);
    }

    @Test
    void freeze_whenAlreadyFrozen_isRefused() {
        when(accountRepository.findByAccountNumber(NUMBER)).thenReturn(Optional.of(account(AccountStatus.FROZEN)));

        assertThatThrownBy(() -> adminAccountService.freeze(NUMBER, ADMIN_ID, ADMIN_NAME,
                new FreezeRequest(FreezeReason.KYC_ISSUE, null)))
                .isInstanceOf(AccountNotActiveException.class);
        verifyNoInteractions(freezeRepository, auditRepository);
    }

    @Test
    void freeze_forOtherReason_needsANote() {
        assertThatThrownBy(() -> adminAccountService.freeze(NUMBER, ADMIN_ID, ADMIN_NAME,
                new FreezeRequest(FreezeReason.OTHER, " ")))
                .isInstanceOf(CommentRequiredException.class);
        verifyNoInteractions(accountRepository, freezeRepository, auditRepository);
    }

    @Test
    void freeze_unknownAccount_throwsNotFound() {
        when(accountRepository.findByAccountNumber("999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminAccountService.freeze("999", ADMIN_ID, ADMIN_NAME,
                new FreezeRequest(FreezeReason.KYC_ISSUE, null)))
                .isInstanceOf(AccountNotFoundException.class);
    }
}