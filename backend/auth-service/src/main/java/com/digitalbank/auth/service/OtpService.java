package com.digitalbank.auth.service;

import com.digitalbank.auth.entity.OtpChannel;
import com.digitalbank.auth.entity.OtpCode;
import com.digitalbank.auth.entity.OtpPurpose;
import com.digitalbank.auth.exception.InvalidOtpException;
import com.digitalbank.auth.exception.OtpRateLimitException;
import com.digitalbank.auth.repository.OtpCodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class OtpService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpCodeRepository otpCodeRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.otp.expiry-minutes}")
    private long expiryMinutes;

    @Value("${app.otp.max-attempts}")
    private int maxAttempts;

    @Value("${app.otp.resend-seconds}")
    private long resendSeconds;

    @Value("${app.otp.register-window-minutes}")
    private long registerWindowMinutes;

    /** For login, sign-up and unlock, where the code isn't tied to anything else. */
    @Transactional
    public String issue(String destination, OtpChannel channel, OtpPurpose purpose) {
        return issue(destination, channel, purpose, null);
    }

    /**
     * Creates a new code, cancels older ones, stores only its hash, and returns the raw code to send.
     * The context says what the code approves, so it can't be used for anything else.
     */
    @Transactional
    public String issue(String destination, OtpChannel channel, OtpPurpose purpose, String context) {
        otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(destination, purpose)
                .filter(last -> last.getCreatedAt().isAfter(LocalDateTime.now().minusSeconds(resendSeconds)))
                .ifPresent(last -> { throw new OtpRateLimitException(); });

        otpCodeRepository.invalidateOpenCodes(destination, purpose);

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));   // keeps leading zeros, e.g. 004219

        OtpCode otp = new OtpCode();
        otp.setDestination(destination);
        otp.setChannel(channel);
        otp.setPurpose(purpose);
        otp.setContext(context);
        otp.setCodeHash(passwordEncoder.encode(code));
        otp.setExpiresAt(LocalDateTime.now().plusMinutes(expiryMinutes));
        otpCodeRepository.save(otp);

        return code;
    }

    @Transactional(noRollbackFor = InvalidOtpException.class)
    public void verify(String destination, OtpPurpose purpose, String code) {
        verify(destination, purpose, null, code);
    }

    /** Checks the code. Success marks it used and verified; a wrong code counts an attempt; the last attempt kills it. */
    @Transactional(noRollbackFor = InvalidOtpException.class)
    public void verify(String destination, OtpPurpose purpose, String context, String code) {
        OtpCode otp = otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(destination, purpose)
                .orElseThrow(InvalidOtpException::new);

        if (otp.isUsed() || otp.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new InvalidOtpException();
        }

        // A right code for something else is as bad as a wrong code
        boolean sameContext = Objects.equals(otp.getContext(), context);
        if (!sameContext || !passwordEncoder.matches(code, otp.getCodeHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            if (otp.getAttempts() >= maxAttempts) {
                otp.setUsed(true);   // too many tries: this code is dead (but NOT verified)
            }
            throw new InvalidOtpException();
        }

        // Only reached when the code is CORRECT
        otp.setUsed(true);                         // single use
        otp.setVerifiedAt(LocalDateTime.now());    // remember when the mobile/email was proven
    }

    /** True if the newest REGISTER code for this mobile was verified recently. */
    @Transactional(readOnly = true)
    public boolean isMobileVerifiedForRegistration(String mobile) {
        return otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(mobile, OtpPurpose.REGISTER)
                .map(OtpCode::getVerifiedAt)
                .filter(at -> at.isAfter(LocalDateTime.now().minusMinutes(registerWindowMinutes)))
                .isPresent();
    }
}