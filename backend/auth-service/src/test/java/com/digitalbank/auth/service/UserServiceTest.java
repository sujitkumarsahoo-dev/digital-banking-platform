package com.digitalbank.auth.service;

import com.digitalbank.auth.dto.LoginRequest;
import com.digitalbank.auth.dto.RegisterRequest;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.entity.UserStatus;
import com.digitalbank.auth.exception.AccountLockedException;
import com.digitalbank.auth.exception.DuplicateResourceException;
import com.digitalbank.auth.exception.InvalidCredentialsException;
import com.digitalbank.auth.repository.UserRepository;
import com.digitalbank.auth.dto.OtpCodeRequest;
import com.digitalbank.auth.entity.OtpPurpose;
import com.digitalbank.auth.exception.InvalidOtpException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    public static final String MAIL = "amit.patel@example.com";
    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock TokenService tokenService;
    @Mock RefreshTokenService refreshTokenService;
    @Mock OtpService otpService;
    @Mock ApplicationEventPublisher eventPublisher;

    @InjectMocks UserService userService;

    private User user;

    @BeforeEach
    void setUp() {
        // @Value fields aren't filled outside Spring, so set them by hand
        ReflectionTestUtils.setField(userService, "maxFailedLogins", 5);
        ReflectionTestUtils.setField(userService, "lockHours", 24L);

        user = new User();
        user.setId(1L);
        user.setEmail(MAIL);
        user.setPasswordHash("hashed");
        user.setStatus(UserStatus.ACTIVE);
    }

    @Test
    void login_withCorrectPassword_returnsTokensAndResetsCounter() {
        user.setFailedLoginAttempts(3);
        when(userRepository.findByEmail(MAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Test@1234", "hashed")).thenReturn(true);
        when(tokenService.createAccessToken(user)).thenReturn("access-token");
        when(refreshTokenService.create(user)).thenReturn("refresh-token");

        // Capital letters on purpose: email lookup must be case-insensitive
        LoginResult result = userService.login(new LoginRequest("Amit.Patel@Example.com", "Test@1234"));

        assertThat(result.response().accessToken()).isEqualTo("access-token");
        assertThat(result.refreshToken()).isEqualTo("refresh-token");
        assertThat(user.getFailedLoginAttempts()).isZero();
        assertThat(user.getLockedUntil()).isNull();
    }

    @Test
    void login_withUnknownMobile_throwsInvalidCredentials() {
        when(userRepository.findByMobile("9999999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.login(new LoginRequest("9999999999", "Test@1234")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_withWrongPassword_addsOneToCounter() {
        when(userRepository.findByEmail(MAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Wrong@123", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> userService.login(new LoginRequest(MAIL, "Wrong@123")))
                .isInstanceOf(InvalidCredentialsException.class);

        assertThat(user.getFailedLoginAttempts()).isEqualTo(1);
        assertThat(user.getLockedUntil()).isNull();
        verify(refreshTokenService, never()).create(any());
        verify(eventPublisher, never()).publishEvent(any(AccountLockedEvent.class));
    }

    @Test
    void login_fifthWrongPassword_locksAccountFor24Hours() {
        user.setFailedLoginAttempts(4);
        when(userRepository.findByEmail(MAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Wrong@123", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> userService.login(new LoginRequest(MAIL, "Wrong@123")))
                .isInstanceOf(AccountLockedException.class);

        assertThat(user.getLockedUntil()).isAfter(LocalDateTime.now().plusHours(23));
        assertThat(user.getFailedLoginAttempts()).isZero();
        verify(eventPublisher).publishEvent(any(AccountLockedEvent.class));
    }

    @Test
    void login_whileLocked_isRefusedEvenWithCorrectPassword() {
        user.setLockedUntil(LocalDateTime.now().plusHours(1));
        when(userRepository.findByEmail(MAIL)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.login(new LoginRequest(MAIL, "Test@1234")))
                .isInstanceOf(AccountLockedException.class);

        // The password must not even be checked while locked
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void register_withExistingMobile_throwsAndSavesNothing() {
        when(userRepository.existsByMobile("9988776655")).thenReturn(true);
        RegisterRequest request = new RegisterRequest(
                "Amit", "Kumar", "Patel", MAIL, "9988776655", "Test@1234");

        assertThatThrownBy(() -> userService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("An account already exists. Please sign in.");

        verify(userRepository, never()).save(any());
    }

    @Test
    void loginWithOtp_withValidCode_returnsTokens() {
        when(userRepository.findByEmail(MAIL)).thenReturn(Optional.of(user));
        when(tokenService.createAccessToken(user)).thenReturn("access-token");
        when(refreshTokenService.create(user)).thenReturn("refresh-token");

        LoginResult result = userService.loginWithOtp(new OtpCodeRequest(MAIL, "123456"));

        verify(otpService).verify(MAIL, OtpPurpose.LOGIN, "123456");
        assertThat(result.response().accessToken()).isEqualTo("access-token");
    }

    @Test
    void loginWithOtp_whenLocked_isRefusedAndCodeIsNotUsed() {
        user.setLockedUntil(LocalDateTime.now().plusHours(1));
        when(userRepository.findByEmail(MAIL)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.loginWithOtp(new OtpCodeRequest(MAIL, "123456")))
                .isInstanceOf(AccountLockedException.class);
        verify(otpService, never()).verify(anyString(), any(), anyString());
    }

    @Test
    void loginWithOtp_unknownUser_givesSameErrorAsWrongCode() {
        when(userRepository.findByMobile("9999999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.loginWithOtp(new OtpCodeRequest("9999999999", "123456")))
                .isInstanceOf(InvalidOtpException.class);
    }

    @Test
    void unlock_withValidCode_clearsLockAndCounter() {
        user.setLockedUntil(LocalDateTime.now().plusHours(20));
        user.setFailedLoginAttempts(2);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        userService.unlock(new OtpCodeRequest(EMAIL, "123456"));

        verify(otpService).verify(EMAIL, OtpPurpose.UNLOCK, "123456");
        assertThat(user.getLockedUntil()).isNull();
        assertThat(user.getFailedLoginAttempts()).isZero();
    }
}