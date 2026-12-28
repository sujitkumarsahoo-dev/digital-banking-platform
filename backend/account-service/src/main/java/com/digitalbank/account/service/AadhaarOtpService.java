package com.digitalbank.account.service;

import com.digitalbank.account.entity.AadhaarVerification;
import com.digitalbank.account.exception.AadhaarOtpException;
import com.digitalbank.account.repository.AadhaarVerificationRepository;
import com.digitalbank.account.sender.AadhaarOtpSender;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AadhaarOtpService {

    private static final Duration RESEND_AFTER = Duration.ofMinutes(1);
    private static final Duration CODE_VALID_FOR = Duration.ofMinutes(5);
    private static final Duration SUBMIT_WITHIN = Duration.ofMinutes(30);
    private static final int MAX_ATTEMPTS = 3;

    private final AadhaarVerificationRepository verificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AadhaarOtpSender otpSender;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public void sendCode(Long userId, String aadhaarNumber) {
        AadhaarVerification verification = verificationRepository.findById(userId)
                .orElseGet(AadhaarVerification::new);
        if (verification.getSentAt() != null && !isOlderThan(verification.getSentAt(), RESEND_AFTER)) {
            throw AadhaarOtpException.tooSoon();
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        verification.setUserId(userId);
        verification.setAadhaarHash(passwordEncoder.encode(aadhaarNumber));
        verification.setCodeHash(passwordEncoder.encode(code));
        verification.setAttempts(0);
        verification.setSentAt(LocalDateTime.now());
        verification.setVerifiedAt(null);
        verificationRepository.save(verification);

        otpSender.send(aadhaarNumber, code);
    }

    /** noRollbackFor keeps the wrong-attempt count even though an exception is thrown. */
    @Transactional(noRollbackFor = AadhaarOtpException.class)
    public void verify(Long userId, String aadhaarNumber, String code) {
        AadhaarVerification verification = verificationRepository.findById(userId)
                .orElseThrow(AadhaarOtpException::invalidCode);
        if (verification.getVerifiedAt() != null
                || verification.getAttempts() >= MAX_ATTEMPTS
                || isOlderThan(verification.getSentAt(), CODE_VALID_FOR)) {
            throw AadhaarOtpException.invalidCode();
        }
        if (!passwordEncoder.matches(aadhaarNumber, verification.getAadhaarHash())
                || !passwordEncoder.matches(code, verification.getCodeHash())) {
            verification.setAttempts(verification.getAttempts() + 1);
            throw AadhaarOtpException.invalidCode();
        }
        verification.setVerifiedAt(LocalDateTime.now());
    }

    /** Called when the KYC is submitted: the same Aadhaar must be verified, and it can be used only once. */
    @Transactional
    public void useVerified(Long userId, String aadhaarNumber) {
        AadhaarVerification verification = verificationRepository.findById(userId)
                .orElseThrow(AadhaarOtpException::notVerified);
        if (verification.getVerifiedAt() == null
                || isOlderThan(verification.getVerifiedAt(), SUBMIT_WITHIN)
                || !passwordEncoder.matches(aadhaarNumber, verification.getAadhaarHash())) {
            throw AadhaarOtpException.notVerified();
        }
        verificationRepository.delete(verification);
    }

    private boolean isOlderThan(LocalDateTime time, Duration age) {
        return time.plus(age).isBefore(LocalDateTime.now());
    }
}