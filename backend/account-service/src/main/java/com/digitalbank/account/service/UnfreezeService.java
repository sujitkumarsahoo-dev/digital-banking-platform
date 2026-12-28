package com.digitalbank.account.service;

import com.digitalbank.account.dto.CreateUnfreezeRequest;
import com.digitalbank.account.dto.UnfreezeDecisionRequest;
import com.digitalbank.account.dto.UnfreezeRequestView;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.AdminAction;
import com.digitalbank.account.entity.AdminAuditLog;
import com.digitalbank.account.entity.UnfreezeRequest;
import com.digitalbank.account.entity.UnfreezeStatus;
import com.digitalbank.account.exception.AccountNotFoundException;
import com.digitalbank.account.exception.CommentRequiredException;
import com.digitalbank.account.exception.UnfreezeException;
import com.digitalbank.account.repository.AccountFreezeRepository;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.AdminAuditLogRepository;
import com.digitalbank.account.repository.UnfreezeRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UnfreezeService {

    private final AccountRepository accountRepository;
    private final AccountFreezeRepository freezeRepository;
    private final UnfreezeRequestRepository requestRepository;
    private final AdminAuditLogRepository auditRepository;

    /** First admin: asks for the account to be unfrozen. The account stays frozen for now. */
    @Transactional
    public UnfreezeRequestView request(String accountNumber, Long adminId, String adminName,
                                       CreateUnfreezeRequest body) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(AccountNotFoundException::new);
        if (account.getStatus() != AccountStatus.FROZEN) {
            throw UnfreezeException.notFrozen(accountNumber);
        }
        if (requestRepository.existsByAccountIdAndStatus(account.getId(), UnfreezeStatus.PENDING)) {
            throw UnfreezeException.alreadyRequested(accountNumber);
        }

        UnfreezeRequest request = new UnfreezeRequest();
        request.setAccountId(account.getId());
        request.setReason(body.reason().trim());
        request.setStatus(UnfreezeStatus.PENDING);
        request.setRequestedBy(adminId);
        request.setRequestedByName(adminName);
        requestRepository.save(request);

        audit(adminId, adminName, AdminAction.UNFREEZE_REQUESTED, accountNumber, request.getReason());
        return UnfreezeRequestView.from(request, accountNumber);
    }

    @Transactional(readOnly = true)
    public List<UnfreezeRequestView> pending() {
        List<UnfreezeRequest> requests = requestRepository.findByStatusOrderByIdAsc(UnfreezeStatus.PENDING);
        List<Long> accountIds = requests.stream().map(UnfreezeRequest::getAccountId).toList();
        Map<Long, String> numbers = accountRepository.findAllById(accountIds).stream()
                .collect(Collectors.toMap(Account::getId, Account::getAccountNumber));
        return requests.stream()
                .map(request -> UnfreezeRequestView.from(request, numbers.get(request.getAccountId())))
                .toList();
    }

    /** Second admin: approves (the account becomes active) or rejects (it stays frozen). */
    @Transactional
    public UnfreezeRequestView decide(Long requestId, Long adminId, String adminName, UnfreezeDecisionRequest body) {
        UnfreezeRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> UnfreezeException.requestNotFound(requestId));
        if (request.getStatus() != UnfreezeStatus.PENDING) {
            throw UnfreezeException.alreadyDecided(requestId);
        }
        if (adminId.equals(request.getRequestedBy())) {
            throw UnfreezeException.sameAdmin();
        }
        String note = isBlank(body.note()) ? null : body.note().trim();
        if (!body.approved() && note == null) {
            throw new CommentRequiredException();
        }
        Account account = accountRepository.findById(request.getAccountId())
                .orElseThrow(AccountNotFoundException::new);

        if (body.approved()) {
            activate(account);
        }
        request.setStatus(body.approved() ? UnfreezeStatus.APPROVED : UnfreezeStatus.REJECTED);
        request.setDecidedBy(adminId);
        request.setDecidedByName(adminName);
        request.setDecisionNote(note);
        request.setDecidedAt(LocalDateTime.now());

        audit(adminId, adminName,
                body.approved() ? AdminAction.UNFREEZE_APPROVED : AdminAction.UNFREEZE_REJECTED,
                account.getAccountNumber(), note);
        return UnfreezeRequestView.from(request, account.getAccountNumber());
    }

    // ---------- private helpers ----------

    private void activate(Account account) {
        if (account.getStatus() != AccountStatus.FROZEN) {
            throw UnfreezeException.notFrozen(account.getAccountNumber());
        }
        account.setStatus(AccountStatus.ACTIVE);
        freezeRepository.findFirstByAccountIdAndUnfrozenAtIsNull(account.getId())
                .ifPresent(freeze -> freeze.setUnfrozenAt(LocalDateTime.now()));
    }

    private void audit(Long adminId, String adminName, AdminAction action, String target, String detail) {
        AdminAuditLog log = new AdminAuditLog();
        log.setActorId(adminId);
        log.setActorName(adminName);
        log.setAction(action);
        log.setTarget(target);
        log.setDetail(detail);
        auditRepository.save(log);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}