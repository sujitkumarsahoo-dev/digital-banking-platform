package com.digitalbank.account.service;

import com.digitalbank.account.dto.AccountResponse;
import com.digitalbank.account.dto.OpenAccountRequest;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.exception.AccountAlreadyExistsException;
import com.digitalbank.account.exception.AccountNotFoundException;
import com.digitalbank.account.exception.KycNotApprovedException;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.KycApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AccountService {

    private static final String ACCOUNT_PREFIX = "5001";

    private final AccountRepository accountRepository;
    private final KycApplicationRepository kycRepository;

    @Transactional
    public AccountResponse open(Long userId, OpenAccountRequest request) {
        boolean kycApproved = kycRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                .map(kyc -> kyc.getStatus() == KycStatus.APPROVED)
                .orElse(false);
        if (!kycApproved) {
            throw new KycNotApprovedException();
        }
        if (accountRepository.existsByUserIdAndType(userId, request.type())) {
            throw new AccountAlreadyExistsException(request.type().name());
        }

        Account account = new Account();
        account.setUserId(userId);
        account.setType(request.type());
        account.setAccountNumber(ACCOUNT_PREFIX + String.format("%08d", accountRepository.nextAccountSequence()));
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(AccountStatus.ACTIVE);

        return AccountResponse.from(accountRepository.save(account));
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> listMine(Long userId) {
        return accountRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .map(AccountResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getMine(Long userId, String accountNumber) {
        return accountRepository.findByAccountNumberAndUserId(accountNumber, userId)
                .map(AccountResponse::from)
                .orElseThrow(AccountNotFoundException::new);   // someone else's account looks exactly like "not found"
    }
}