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
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.exception.AccountNotActiveException;
import com.digitalbank.account.exception.AccountNotFoundException;
import com.digitalbank.account.exception.CommentRequiredException;
import com.digitalbank.account.repository.AccountFreezeRepository;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.AdminAuditLogRepository;
import com.digitalbank.account.repository.KycApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminAccountService {

    private static final int MAX_PAGE_SIZE = 100;

    private final AccountRepository accountRepository;
    private final AccountFreezeRepository freezeRepository;
    private final AdminAuditLogRepository auditRepository;
    private final KycApplicationRepository kycRepository;

    @Transactional(readOnly = true)
    public PageResponse<AdminAccountResponse> list(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<Account> accounts = accountRepository.findAll(PageRequest.of(safePage, safeSize, Sort.by("id")));

        Map<Long, String> names = customerNames(accounts.getContent());
        List<AdminAccountResponse> items = accounts.getContent().stream()
                .map(account -> AdminAccountResponse.from(account, names.get(account.getUserId())))
                .toList();
        return new PageResponse<>(items, safePage, safeSize, accounts.getTotalElements(), accounts.getTotalPages());
    }

    /** Status, freeze record and audit row are saved together, or not at all. */
    @Transactional
    public AdminAccountResponse freeze(String accountNumber, Long adminId, String adminName, FreezeRequest request) {
        String note = isBlank(request.note()) ? null : request.note().trim();
        if (request.reason() == FreezeReason.OTHER && note == null) {
            throw new CommentRequiredException();
        }
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(AccountNotFoundException::new);
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException(accountNumber);
        }
        account.setStatus(AccountStatus.FROZEN);

        AccountFreeze freeze = new AccountFreeze();
        freeze.setAccountId(account.getId());
        freeze.setReason(request.reason());
        freeze.setNote(note);
        freeze.setFrozenBy(adminId);
        freeze.setFrozenByName(adminName);
        freezeRepository.save(freeze);

        String detail = note == null ? request.reason().name() : request.reason() + ": " + note;
        audit(adminId, adminName, AdminAction.ACCOUNT_FROZEN, accountNumber, detail);

        return AdminAccountResponse.from(account,
                customerNames(List.of(account)).get(account.getUserId()));
    }

    // ---------- private helpers ----------

    /** User id to name, from the approved KYC. One query for the whole page. */
    private Map<Long, String> customerNames(List<Account> accounts) {
        List<Long> userIds = accounts.stream().map(Account::getUserId).distinct().toList();
        Map<Long, String> names = new HashMap<>();
        kycRepository.findByUserIdInAndStatus(userIds, KycStatus.APPROVED)
                .forEach(kyc -> names.put(kyc.getUserId(), kyc.getCustomerName()));
        return names;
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