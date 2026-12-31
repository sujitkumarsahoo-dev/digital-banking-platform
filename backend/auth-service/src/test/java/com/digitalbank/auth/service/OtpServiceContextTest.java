package com.digitalbank.auth.service;

import com.digitalbank.auth.entity.OtpChannel;
import com.digitalbank.auth.entity.OtpCode;
import com.digitalbank.auth.entity.OtpPurpose;
import com.digitalbank.auth.exception.InvalidOtpException;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OtpServiceContextTest {

    private static final String MOBILE = "9988776655";
    private static final String AMIT = "500100000001";

    @Mock OtpCodeRepository otpCodeRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks OtpService otpService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(otpService, "expiryMinutes", 5L);
        ReflectionTestUtils.setField(otpService, "maxAttempts", 3);
        ReflectionTestUtils.setField(otpService, "resendSeconds", 60L);
    }

    @Test
    void issue_remembersWhatTheCodeApproves() {
        when(passwordEncoder.encode(anyString())).thenReturn("hash");

        otpService.issue(MOBILE, OtpChannel.SMS, OtpPurpose.ADD_PAYEE, AMIT);

        ArgumentCaptor<OtpCode> saved = ArgumentCaptor.forClass(OtpCode.class);
        verify(otpCodeRepository).save(saved.capture());
        assertThat(saved.getValue().getContext()).isEqualTo(AMIT);
    }

    @Test
    void rightCodeForTheSamePayee_works() {
        OtpCode otp = codeForAmit();
        when(passwordEncoder.matches("123456", "hash")).thenReturn(true);

        otpService.verify(MOBILE, OtpPurpose.ADD_PAYEE, AMIT, "123456");

        assertThat(otp.isUsed()).isTrue();
        assertThat(otp.getVerifiedAt()).isNotNull();
    }

    @Test
    void rightCodeForAnotherPayee_isRefusedAndCounted() {
        OtpCode otp = codeForAmit();

        assertThatThrownBy(() -> otpService.verify(MOBILE, OtpPurpose.ADD_PAYEE, "500100000009", "123456"))
                .isInstanceOf(InvalidOtpException.class);

        assertThat(otp.getAttempts()).isEqualTo(1);
        assertThat(otp.getVerifiedAt()).isNull();
    }

    private OtpCode codeForAmit() {
        OtpCode otp = new OtpCode();
        otp.setDestination(MOBILE);
        otp.setPurpose(OtpPurpose.ADD_PAYEE);
        otp.setContext(AMIT);
        otp.setCodeHash("hash");
        otp.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        when(otpCodeRepository.findFirstByDestinationAndPurposeOrderByCreatedAtDesc(MOBILE, OtpPurpose.ADD_PAYEE))
                .thenReturn(Optional.of(otp));
        return otp;
    }
}