package com.digitalbank.account.service;

import com.digitalbank.account.entity.AadhaarVerification;
import com.digitalbank.account.exception.AadhaarOtpException;
import com.digitalbank.account.repository.AadhaarVerificationRepository;
import com.digitalbank.account.sender.AadhaarOtpSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AadhaarOtpServiceTest {

    private static final Long USER_ID = 2L;
    private static final String AADHAAR = "234567890123";
    private static final String OTHER_AADHAAR = "999988887777";
    private static final String CODE = "123456";

    @Mock AadhaarVerificationRepository verificationRepository;
    @Mock AadhaarOtpSender otpSender;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);        // low strength keeps tests fast
    private AadhaarOtpService service;

    @BeforeEach
    void setUp() {
        service = new AadhaarOtpService(verificationRepository, encoder, otpSender);
    }

    /** A code that was sent some minutes ago and not used yet. */
    private AadhaarVerification codeSentMinutesAgo(long minutes) {
        AadhaarVerification verification = new AadhaarVerification();
        verification.setUserId(USER_ID);
        verification.setAadhaarHash(encoder.encode(AADHAAR));
        verification.setCodeHash(encoder.encode(CODE));
        verification.setSentAt(LocalDateTime.now().minusMinutes(minutes));
        when(verificationRepository.findById(USER_ID)).thenReturn(Optional.of(verification));
        return verification;
    }

    // ---------- send ----------

    @Test
    void sendCode_storesOnlyHashes_andSendsTheCode() {
        when(verificationRepository.findById(USER_ID)).thenReturn(Optional.empty());

        service.sendCode(USER_ID, AADHAAR);

        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(otpSender).send(eq(AADHAAR), code.capture());
        assertThat(code.getValue()).matches("\\d{6}");

        ArgumentCaptor<AadhaarVerification> saved = ArgumentCaptor.forClass(AadhaarVerification.class);
        verify(verificationRepository).save(saved.capture());
        assertThat(saved.getValue().getAadhaarHash()).doesNotContain(AADHAAR);
        assertThat(encoder.matches(code.getValue(), saved.getValue().getCodeHash())).isTrue();
    }

    @Test
    void sendCode_againWithinAMinute_isRefused() {
        codeSentMinutesAgo(0);

        assertThatThrownBy(() -> service.sendCode(USER_ID, AADHAAR))
                .isInstanceOf(AadhaarOtpException.class)
                .hasMessageContaining("wait a minute");
        verifyNoInteractions(otpSender);
    }

    // ---------- verify ----------

    @Test
    void verify_withTheRightCode_marksItVerified() {
        AadhaarVerification verification = codeSentMinutesAgo(1);

        service.verify(USER_ID, AADHAAR, CODE);

        assertThat(verification.getVerifiedAt()).isNotNull();
    }

    @Test
    void verify_withAWrongCode_countsTheAttempt() {
        AadhaarVerification verification = codeSentMinutesAgo(1);

        assertThatThrownBy(() -> service.verify(USER_ID, AADHAAR, "000000"))
                .isInstanceOf(AadhaarOtpException.class);
        assertThat(verification.getAttempts()).isEqualTo(1);
        assertThat(verification.getVerifiedAt()).isNull();
    }

    @Test
    void verify_afterThreeWrongCodes_refusesEvenTheRightOne() {
        codeSentMinutesAgo(1).setAttempts(3);

        assertThatThrownBy(() -> service.verify(USER_ID, AADHAAR, CODE))
                .isInstanceOf(AadhaarOtpException.class);
    }

    @Test
    void verify_afterFiveMinutes_isRefused() {
        codeSentMinutesAgo(6);

        assertThatThrownBy(() -> service.verify(USER_ID, AADHAAR, CODE))
                .isInstanceOf(AadhaarOtpException.class);
    }

    // ---------- use ----------

    @Test
    void useVerified_withTheSameAadhaar_deletesTheRow() {
        AadhaarVerification verification = codeSentMinutesAgo(5);
        verification.setVerifiedAt(LocalDateTime.now().minusMinutes(4));

        service.useVerified(USER_ID, AADHAAR);

        verify(verificationRepository).delete(verification);
    }

    @Test
    void useVerified_withAnotherAadhaar_isRefused() {
        codeSentMinutesAgo(5).setVerifiedAt(LocalDateTime.now().minusMinutes(4));

        assertThatThrownBy(() -> service.useVerified(USER_ID, OTHER_AADHAAR))
                .isInstanceOf(AadhaarOtpException.class);
        verify(verificationRepository, never()).delete(any());
    }

    @Test
    void useVerified_beforeVerifying_isRefused() {
        codeSentMinutesAgo(1);

        assertThatThrownBy(() -> service.useVerified(USER_ID, AADHAAR))
                .isInstanceOf(AadhaarOtpException.class)
                .hasMessageContaining("verify your Aadhaar");
    }
}