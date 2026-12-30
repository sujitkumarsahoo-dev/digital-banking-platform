package com.digitalbank.account.service;

import com.digitalbank.account.client.OtpClient;
import com.digitalbank.account.dto.AddPayeeRequest;
import com.digitalbank.account.dto.PayeeCodeRequest;
import com.digitalbank.account.dto.PayeePreview;
import com.digitalbank.account.dto.PayeeResponse;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.Beneficiary;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.exception.PayeeException;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.BeneficiaryRepository;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.util.NameMask;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/** Not @Transactional on purpose: we must not hold a database connection while waiting for auth-service. */
@Service
@RequiredArgsConstructor
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaryRepository;
    private final AccountRepository accountRepository;
    private final KycApplicationRepository kycRepository;
    private final OtpClient otpClient;

    @Value("${app.bank.ifsc}")
    private String ourIfsc = "SKSB0000001";

    @Value("${app.payee.full-limit-after-minutes}")
    private long waitMinutes = 30;

    /** Step 1: check the account, send the code, and show the name partly hidden. */
    public PayeePreview sendCode(Long userId, String customerToken, PayeeCodeRequest request) {
        if (!ourIfsc.equalsIgnoreCase(request.ifsc().trim())) {
            throw PayeeException.otherBank();
        }
        Account receiver = checkedReceiver(userId, request.accountNumber());
        otpClient.sendPayeeCode(customerToken, request.accountNumber());
        return new PayeePreview(request.accountNumber(), maskedNameOf(receiver),
                "Check the name. We have sent a code to your mobile.");
    }

    /** Step 2: check the code and save the payee. */
    public PayeeResponse add(Long userId, String customerToken, AddPayeeRequest request) {
        Account receiver = checkedReceiver(userId, request.accountNumber());
        otpClient.checkPayeeCode(customerToken, request.accountNumber(), request.code());

        Beneficiary payee = new Beneficiary();
        payee.setUserId(userId);
        payee.setAccountNumber(request.accountNumber());
        payee.setNickname(request.nickname().trim());
        payee.setMaskedName(maskedNameOf(receiver));
        payee.setCreatedAt(Instant.now());
        return PayeeResponse.from(beneficiaryRepository.save(payee), waitTime());
    }

    public List<PayeeResponse> listMine(Long userId) {
        return beneficiaryRepository.findByUserIdOrderByNicknameAsc(userId).stream()
                .map(payee -> PayeeResponse.from(payee, waitTime()))
                .toList();
    }

    public void delete(Long userId, Long payeeId) {
        Beneficiary payee = beneficiaryRepository.findByIdAndUserId(payeeId, userId)
                .orElseThrow(PayeeException::payeeNotFound);
        beneficiaryRepository.delete(payee);
    }

    // ---------- private helpers ----------

    /** A frozen account can still receive money, so only a closed one is refused. */
    private Account checkedReceiver(Long userId, String accountNumber) {
        Account receiver = accountRepository.findByAccountNumber(accountNumber)
                .filter(account -> account.getStatus() != AccountStatus.CLOSED)
                .orElseThrow(PayeeException::accountNotFound);
        if (receiver.getUserId().equals(userId)) {
            throw PayeeException.ownAccount();
        }
        if (beneficiaryRepository.existsByUserIdAndAccountNumber(userId, accountNumber)) {
            throw PayeeException.alreadySaved();
        }
        return receiver;
    }

    private String maskedNameOf(Account account) {
        return kycRepository.findByUserIdInAndStatus(List.of(account.getUserId()), KycStatus.APPROVED).stream()
                .map(KycApplication::getCustomerName)
                .filter(Objects::nonNull)
                .findFirst()
                .map(NameMask::mask)
                .orElse("Account holder");
    }

    private Duration waitTime() {
        return Duration.ofMinutes(waitMinutes);
    }
}