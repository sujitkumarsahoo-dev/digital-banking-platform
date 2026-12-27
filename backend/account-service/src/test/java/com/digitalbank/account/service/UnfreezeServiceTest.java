package com.digitalbank.account.service;

import com.digitalbank.account.dto.CreateUnfreezeRequest;
import com.digitalbank.account.dto.UnfreezeDecisionRequest;
import com.digitalbank.account.dto.UnfreezeRequestView;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountFreeze;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.AdminAction;
import com.digitalbank.account.entity.AdminAuditLog;
import com.digitalbank.account.entity.UnfreezeRequest;
import com.digitalbank.account.entity.UnfreezeStatus;
import com.digitalbank.account.exception.CommentRequiredException;
import com.digitalbank.account.exception.UnfreezeException;
import com.digitalbank.account.repository.AccountFreezeRepository;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.AdminAuditLogRepository;
import com.digitalbank.account.repository.UnfreezeRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UnfreezeServiceTest {

    private static final String NUMBER = "500100000003";
    private static final Long ACCOUNT_ID = 1L;
    private static final Long REQUEST_ID = 20L;
    private static final Long FIRST_ADMIN = 6L;
    private static final Long SECOND_ADMIN = 7L;
    private static final CreateUnfreezeRequest REASON = new CreateUnfreezeRequest("Address proof verified");

    @Mock AccountRepository accountRepository;
    @Mock AccountFreezeRepository freezeRepository;
    @Mock UnfreezeRequestRepository requestRepository;
    @Mock AdminAuditLogRepository auditRepository;

    @InjectMocks UnfreezeService unfreezeService;

    private Account account(AccountStatus status) {
        Account account = new Account();
        account.setId(ACCOUNT_ID);
        account.setAccountNumber(NUMBER);
        account.setStatus(status);
        return account;
    }

    /** A request made by the first admin. */
    private UnfreezeRequest existingRequest(UnfreezeStatus status) {
        UnfreezeRequest request = new UnfreezeRequest();
        request.setId(REQUEST_ID);
        request.setAccountId(ACCOUNT_ID);
        request.setStatus(status);
        request.setRequestedBy(FIRST_ADMIN);
        when(requestRepository.findById(REQUEST_ID)).thenReturn(Optional.of(request));
        return request;
    }

    private AdminAction auditedAction() {
        ArgumentCaptor<AdminAuditLog> audit = ArgumentCaptor.forClass(AdminAuditLog.class);
        verify(auditRepository).save(audit.capture());
        return audit.getValue().getAction();
    }

    // ---------- request ----------

    @Test
    void request_isPending_andAccountStaysFrozen() {
        Account account = account(AccountStatus.FROZEN);
        when(accountRepository.findByAccountNumber(NUMBER)).thenReturn(Optional.of(account));

        UnfreezeRequestView view = unfreezeService.request(NUMBER, FIRST_ADMIN, "Admin One", REASON);

        assertThat(view.status()).isEqualTo(UnfreezeStatus.PENDING);
        assertThat(account.getStatus()).isEqualTo(AccountStatus.FROZEN);
        assertThat(auditedAction()).isEqualTo(AdminAction.UNFREEZE_REQUESTED);
    }

    @Test
    void request_forActiveAccount_isRefused() {
        when(accountRepository.findByAccountNumber(NUMBER)).thenReturn(Optional.of(account(AccountStatus.ACTIVE)));

        assertThatThrownBy(() -> unfreezeService.request(NUMBER, FIRST_ADMIN, "Admin One", REASON))
                .isInstanceOf(UnfreezeException.class)
                .hasMessageContaining("not frozen");
        verifyNoInteractions(requestRepository, auditRepository);
    }

    @Test
    void request_whenOneIsAlreadyOpen_isRefused() {
        when(accountRepository.findByAccountNumber(NUMBER)).thenReturn(Optional.of(account(AccountStatus.FROZEN)));
        when(requestRepository.existsByAccountIdAndStatus(ACCOUNT_ID, UnfreezeStatus.PENDING)).thenReturn(true);

        assertThatThrownBy(() -> unfreezeService.request(NUMBER, FIRST_ADMIN, "Admin One", REASON))
                .isInstanceOf(UnfreezeException.class)
                .hasMessageContaining("already has an open");
        verify(requestRepository, never()).save(any());
    }

    // ---------- decision ----------

    @Test
    void approve_bySecondAdmin_activatesTheAccount() {
        UnfreezeRequest request = existingRequest(UnfreezeStatus.PENDING);
        Account account = account(AccountStatus.FROZEN);
        AccountFreeze freeze = new AccountFreeze();
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(freezeRepository.findFirstByAccountIdAndUnfrozenAtIsNull(ACCOUNT_ID)).thenReturn(Optional.of(freeze));

        unfreezeService.decide(REQUEST_ID, SECOND_ADMIN, "Admin Two", new UnfreezeDecisionRequest(true, null));

        assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(request.getStatus()).isEqualTo(UnfreezeStatus.APPROVED);
        assertThat(request.getDecidedBy()).isEqualTo(SECOND_ADMIN);
        assertThat(freeze.getUnfrozenAt()).isNotNull();
        assertThat(auditedAction()).isEqualTo(AdminAction.UNFREEZE_APPROVED);
    }

    @Test
    void reject_keepsTheAccountFrozen() {
        UnfreezeRequest request = existingRequest(UnfreezeStatus.PENDING);
        Account account = account(AccountStatus.FROZEN);
        when(accountRepository.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        unfreezeService.decide(REQUEST_ID, SECOND_ADMIN, "Admin Two",
                new UnfreezeDecisionRequest(false, "Proof is not clear"));

        assertThat(account.getStatus()).isEqualTo(AccountStatus.FROZEN);
        assertThat(request.getStatus()).isEqualTo(UnfreezeStatus.REJECTED);
        assertThat(auditedAction()).isEqualTo(AdminAction.UNFREEZE_REJECTED);
    }

    @Test
    void reject_withoutNote_isRefused() {
        existingRequest(UnfreezeStatus.PENDING);

        assertThatThrownBy(() -> unfreezeService.decide(REQUEST_ID, SECOND_ADMIN, "Admin Two",
                new UnfreezeDecisionRequest(false, " ")))
                .isInstanceOf(CommentRequiredException.class);
        verifyNoInteractions(accountRepository, auditRepository);
    }

    @Test
    void decide_byTheSameAdmin_isRefused() {
        existingRequest(UnfreezeStatus.PENDING);

        assertThatThrownBy(() -> unfreezeService.decide(REQUEST_ID, FIRST_ADMIN, "Admin One",
                new UnfreezeDecisionRequest(true, null)))
                .isInstanceOf(UnfreezeException.class)
                .hasMessageContaining("different admin");
        verifyNoInteractions(accountRepository, auditRepository);
    }

    @Test
    void decide_twice_isRefused() {
        existingRequest(UnfreezeStatus.APPROVED);

        assertThatThrownBy(() -> unfreezeService.decide(REQUEST_ID, SECOND_ADMIN, "Admin Two",
                new UnfreezeDecisionRequest(true, null)))
                .isInstanceOf(UnfreezeException.class)
                .hasMessageContaining("already been decided");
        verifyNoInteractions(accountRepository, auditRepository);
    }
}