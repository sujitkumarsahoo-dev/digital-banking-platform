package com.digitalbank.account.service;

import com.digitalbank.account.dto.TransferCheckRequest;
import com.digitalbank.account.dto.TransferCheckResult;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.exception.AccountNotFoundException;
import com.digitalbank.account.exception.MoneyMovementException;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.BeneficiaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/**
 * Finds problems before we send an OTP. Moves no money and locks nothing,
 * so MoneyService checks the same rules again when the money really moves.
 */
@Service
@RequiredArgsConstructor
public class TransferCheckService {

    private final AccountRepository accountRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final BeneficiaryService beneficiaryService;

    @Value("${app.payee.full-limit-after-minutes}")
    private long waitMinutes = 30;

    @Transactional(readOnly = true)
    public TransferCheckResult check(Long userId, TransferCheckRequest request) {
        if (request.fromAccount().equals(request.toAccount())) {
            throw MoneyMovementException.sameAccount();
        }
        Account from = accountRepository.findByAccountNumberAndUserId(request.fromAccount(), userId)
                .orElseThrow(AccountNotFoundException::new);
        SendingRules.checkStatus(from);

        Account receiver = accountRepository.findByAccountNumber(request.toAccount())
                .filter(account -> account.getStatus() != AccountStatus.CLOSED)
                .orElseThrow(MoneyMovementException::receiverNotFound);
        SendingRules.checkBalance(from, request.amount());

        return new TransferCheckResult(
                beneficiaryService.maskedNameOf(receiver),
                isTrusted(userId, receiver),
                receiver.getUserId(),
                beneficiaryService.maskedNameOf(from));
    }

    /** The full limit opens some time after a payee was saved, so a thief can't use a new one at once. */
    private boolean isTrusted(Long userId, Account receiver) {
        if (receiver.getUserId().equals(userId)) {
            return true;
        }
        Instant savedBefore = Instant.now().minus(Duration.ofMinutes(waitMinutes));
        return beneficiaryRepository.findByUserIdAndAccountNumber(userId, receiver.getAccountNumber())
                .filter(payee -> !payee.getCreatedAt().isAfter(savedBefore))
                .isPresent();
    }
}