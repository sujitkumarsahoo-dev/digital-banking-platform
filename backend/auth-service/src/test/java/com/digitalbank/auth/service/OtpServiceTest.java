package com.digitalbank.auth.service;

import com.digitalbank.auth.entity.OtpChannel;
import com.digitalbank.auth.entity.OtpCode;
import com.digitalbank.auth.entity.OtpPurpose;
import com.digitalbank.auth.exception.InvalidOtpException;
import com.digitalbank.auth.exception.OtpRateLimitException;
import com.digitalbank.auth.repository.OtpCodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OtpServiceTest {

    private static final String MOBILE = "9988776655";

    @Mock OtpCodeRepository otpCodeRepository;
    @Mock PasswordEncoder passwordEncoder;

    @InjectMocks OtpService otpService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(otpService, "expiryMinutes", 5L);
        ReflectionTestUtils.setField(otpService, "maxAttempts", 3);
        ReflectionTestUtils.setField(otpService, "resendSeconds", 60L);
        ReflectionTestUtils.setField(otpService, "registerWindowMinutes", 15L);
    }

    private OtpCode openCode() {
        OtpCode otp = new OtpCode();
        otp.setDestination(MOBILE);
        otp.setPurpose(OtpPurpose.LOGIN);
        otp.setCodeHash("hash");
        otp.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        otp.setCreatedAt(LocalDateTime.now().minusMinutes(1));
        return otp;
    }

    @Test
    void issue_returnsSixDigitCode_andStoresOnlyItsHash() {
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.LOGIN))
                .thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hash");

        String code = otpService.issue(MOBILE, OtpChannel.SMS, OtpPurpose.LOGIN);

        assertThat(code).matches("\\d{6}");
        verify(otpCodeRepository).invalidateOpenCodes(MOBILE, OtpPurpose.LOGIN);

        ArgumentCaptor<OtpCode> saved = ArgumentCaptor.forClass(OtpCode.class);
        verify(otpCodeRepository).save(saved.capture());
        assertThat(saved.getValue().getCodeHash()).isEqualTo("hash").isNotEqualTo(code);
        assertThat(saved.getValue().getExpiresAt()).isAfter(LocalDateTime.now().plusMinutes(4));
    }

    @Test
    void issue_withinCooldown_isRefused() {
        OtpCode recent = openCode();
        recent.setCreatedAt(LocalDateTime.now().minusSeconds(10));
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.LOGIN))
                .thenReturn(Optional.of(recent));

        assertThatThrownBy(() -> otpService.issue(MOBILE, OtpChannel.SMS, OtpPurpose.LOGIN))
                .isInstanceOf(OtpRateLimitException.class);
        verify(otpCodeRepository, never()).save(any());
    }

    @Test
    void verify_correctCode_marksItUsed() {
        OtpCode otp = openCode();
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.LOGIN))
                .thenReturn(Optional.of(otp));
        when(passwordEncoder.matches("123456", "hash")).thenReturn(true);

        otpService.verify(MOBILE, OtpPurpose.LOGIN, "123456");

        assertThat(otp.isUsed()).isTrue();
        assertThat(otp.getVerifiedAt()).isNotNull();
    }

    @Test
    void verify_wrongCode_countsOneAttempt() {
        OtpCode otp = openCode();
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.LOGIN))
                .thenReturn(Optional.of(otp));
        when(passwordEncoder.matches("000000", "hash")).thenReturn(false);

        assertThatThrownBy(() -> otpService.verify(MOBILE, OtpPurpose.LOGIN, "000000"))
                .isInstanceOf(InvalidOtpException.class);

        assertThat(otp.getAttempts()).isEqualTo(1);
        assertThat(otp.isUsed()).isFalse();
    }

    @Test
    void verify_thirdWrongCode_killsTheCode() {
        OtpCode otp = openCode();
        otp.setAttempts(2);
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.LOGIN))
                .thenReturn(Optional.of(otp));
        when(passwordEncoder.matches("000000", "hash")).thenReturn(false);

        assertThatThrownBy(() -> otpService.verify(MOBILE, OtpPurpose.LOGIN, "000000"))
                .isInstanceOf(InvalidOtpException.class);

        assertThat(otp.isUsed()).isTrue();
    }

    @Test
    void verify_expiredCode_isRefusedWithoutCheckingIt() {
        OtpCode otp = openCode();
        otp.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.LOGIN))
                .thenReturn(Optional.of(otp));

        assertThatThrownBy(() -> otpService.verify(MOBILE, OtpPurpose.LOGIN, "123456"))
                .isInstanceOf(InvalidOtpException.class);
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void verify_alreadyUsedCode_isRefused() {
        OtpCode otp = openCode();
        otp.setUsed(true);
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.LOGIN))
                .thenReturn(Optional.of(otp));

        assertThatThrownBy(() -> otpService.verify(MOBILE, OtpPurpose.LOGIN, "123456"))
                .isInstanceOf(InvalidOtpException.class);
    }

    @Test
    void isMobileVerified_recentlyVerifiedCode_isTrue() {
        OtpCode otp = openCode();
        otp.setVerifiedAt(LocalDateTime.now().minusMinutes(2));
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.REGISTER))
                .thenReturn(Optional.of(otp));

        assertThat(otpService.isMobileVerifiedForRegistration(MOBILE)).isTrue();
    }

    @Test
    void isMobileVerified_verifiedTooLongAgo_isFalse() {
        OtpCode otp = openCode();
        otp.setVerifiedAt(LocalDateTime.now().minusMinutes(20));
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.REGISTER))
                .thenReturn(Optional.of(otp));

        assertThat(otpService.isMobileVerifiedForRegistration(MOBILE)).isFalse();
    }

    @Test
    void issue_afterCooldownHasPassed_isAllowed() {
        OtpCode old = openCode();
        old.setCreatedAt(LocalDateTime.now().minusMinutes(2));
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.LOGIN))
                .thenReturn(Optional.of(old));
        when(passwordEncoder.encode(anyString())).thenReturn("hash");

        String code = otpService.issue(MOBILE, OtpChannel.SMS, OtpPurpose.LOGIN);

        assertThat(code).matches("\\d{6}");
        verify(otpCodeRepository).save(any(OtpCode.class));
    }

    @Test
    void verify_whenNoCodeWasEverSent_isRefused() {
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.LOGIN))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> otpService.verify(MOBILE, OtpPurpose.LOGIN, "123456"))
                .isInstanceOf(InvalidOtpException.class);
    }

    @Test
    void isMobileVerified_codeNeverVerified_isFalse() {
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.REGISTER))
                .thenReturn(Optional.of(openCode()));   // verifiedAt is null

        assertThat(otpService.isMobileVerifiedForRegistration(MOBILE)).isFalse();
    }

    @Test
    void isMobileVerified_noCodeAtAll_isFalse() {
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.REGISTER))
                .thenReturn(Optional.empty());

        assertThat(otpService.isMobileVerifiedForRegistration(MOBILE)).isFalse();
    }
}