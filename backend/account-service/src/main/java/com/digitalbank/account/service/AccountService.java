package com.digitalbank.account.service;

import com.digitalbank.account.dto.AccountResponse;
import com.digitalbank.account.dto.OpenAccountRequest;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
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
    private final PincodeAreaRepository pincodeRepository;

    @Transactional
    public AccountResponse open(Long userId, OpenAccountRequest request) {
        KycApplication kyc = kycRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                .filter(latest -> latest.getStatus() == KycStatus.APPROVED)
                .orElseThrow(KycNotApprovedException::new);
        if (accountRepository.existsByUserIdAndType(userId, request.type())) {
            throw new AccountAlreadyExistsException(request.type().name());
        }

        Account account = new Account();
        account.setUserId(userId);
        account.setType(request.type());
        account.setAccountNumber(ACCOUNT_PREFIX + String.format("%08d", accountRepository.nextAccountSequence()));
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(AccountStatus.ACTIVE);
        account.setAreaType(areaOf(kyc.getPincode()));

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

    // ---------- private helpers ----------

    /** RURAL has the lower minimum balance, so a pincode missing from our table never blocks a customer. */
    private AreaType areaOf(String pincode) {
        return pincodeRepository.findById(pincode)
                .map(PincodeArea::getAreaType)
                .orElse(AreaType.RURAL);
    }
}