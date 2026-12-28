package com.digitalbank.auth.service;

import com.digitalbank.auth.dto.LoginRequest;
import com.digitalbank.auth.dto.OtpCodeRequest;
import com.digitalbank.auth.dto.RegisterRequest;
import com.digitalbank.auth.entity.OtpPurpose;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.entity.UserStatus;
import com.digitalbank.auth.event.AccountLockedEvent;
import com.digitalbank.auth.exception.*;
import com.digitalbank.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import com.digitalbank.auth.entity.RefreshToken;
import com.digitalbank.auth.exception.InvalidRefreshTokenException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final String EMAIL = "amit.patel@example.com";
    private static final String PASSWORD = "Test@1234";
    private static final String WRONG_PASSWORD = "Wrong@123";
    private static final String NEW_MOBILE = "7766554433";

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
        user.setEmail(EMAIL);
        user.setPasswordHash("hashed");
        user.setStatus(UserStatus.ACTIVE);
    }

    private RegisterRequest newCustomer() {
        return new RegisterRequest("Neha", null, "Rao", "neha.rao@example.com", NEW_MOBILE, PASSWORD);
    }

    // ---------- password login ----------

    @Test
    void login_withCorrectPassword_returnsTokensAndResetsCounter() {
        user.setFailedLoginAttempts(3);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, "hashed")).thenReturn(true);
        when(tokenService.createAccessToken(user)).thenReturn("access-token");
        when(refreshTokenService.create(user)).thenReturn("refresh-token");

        // Capital letters on purpose: email lookup must be case-insensitive
        LoginResult result = userService.login(new LoginRequest("Amit.Patel@Example.com", PASSWORD));

        assertThat(result.response().accessToken()).isEqualTo("access-token");
        assertThat(result.refreshToken()).isEqualTo("refresh-token");
        assertThat(user.getFailedLoginAttempts()).isZero();
        assertThat(user.getLockedUntil()).isNull();
    }

    @Test
    void login_withUnknownMobile_throwsInvalidCredentials() {
        when(userRepository.findByMobile("9999999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.login(new LoginRequest("9999999999", PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_withWrongPassword_addsOneToCounter() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(WRONG_PASSWORD, "hashed")).thenReturn(false);

        assertThatThrownBy(() -> userService.login(new LoginRequest(EMAIL, WRONG_PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);

        assertThat(user.getFailedLoginAttempts()).isEqualTo(1);
        assertThat(user.getLockedUntil()).isNull();
        verify(refreshTokenService, never()).create(any());
        verify(eventPublisher, never()).publishEvent(any(AccountLockedEvent.class));
    }

    @Test
    void login_fifthWrongPassword_locksAccountFor24Hours() {
        user.setFailedLoginAttempts(4);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(WRONG_PASSWORD, "hashed")).thenReturn(false);

        assertThatThrownBy(() -> userService.login(new LoginRequest(EMAIL, WRONG_PASSWORD)))
                .isInstanceOf(AccountLockedException.class);

        assertThat(user.getLockedUntil()).isAfter(LocalDateTime.now().plusHours(23));
        assertThat(user.getFailedLoginAttempts()).isZero();
        verify(eventPublisher).publishEvent(any(AccountLockedEvent.class));
    }

    @Test
    void login_whileLocked_isRefusedEvenWithCorrectPassword() {
        user.setLockedUntil(LocalDateTime.now().plusHours(1));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(AccountLockedException.class);

        // The password must not even be checked while locked
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    // ---------- registration ----------

    @Test
    void register_withExistingMobile_throwsAndSavesNothing() {
        when(userRepository.existsByMobile(NEW_MOBILE)).thenReturn(true);

        assertThatThrownBy(() -> userService.register(newCustomer()))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("An account already exists. Please sign in.");

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_withoutVerifiedMobile_isRefused() {
        when(otpService.isMobileVerifiedForRegistration(NEW_MOBILE)).thenReturn(false);

        assertThatThrownBy(() -> userService.register(newCustomer()))
                .isInstanceOf(MobileNotVerifiedException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_withVerifiedMobile_savesUser() {
        when(otpService.isMobileVerifiedForRegistration(NEW_MOBILE)).thenReturn(true);
        when(passwordEncoder.encode(PASSWORD)).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        userService.register(newCustomer());

        verify(userRepository).save(any(User.class));
    }

    // ---------- OTP login and unlock ----------

    @Test
    void loginWithOtp_withValidCode_returnsTokens() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(tokenService.createAccessToken(user)).thenReturn("access-token");
        when(refreshTokenService.create(user)).thenReturn("refresh-token");

        LoginResult result = userService.loginWithOtp(new OtpCodeRequest(EMAIL, "123456"));

        verify(otpService).verify(EMAIL, OtpPurpose.LOGIN, "123456");
        assertThat(result.response().accessToken()).isEqualTo("access-token");
    }

    @Test
    void loginWithOtp_whenLocked_isRefusedAndCodeIsNotUsed() {
        user.setLockedUntil(LocalDateTime.now().plusHours(1));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.loginWithOtp(new OtpCodeRequest(EMAIL, "123456")))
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

    // ---------- more registration ----------

    @Test
    void register_withExistingEmail_throws409() {
        when(userRepository.existsByEmail("neha.rao@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(newCustomer()))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessage("Email already in use. Sign in or use a different email.");
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_savesCleanEmailAndHashedPassword() {
        RegisterRequest messy = new RegisterRequest(" Neha ", "  ", "Rao", "  Neha.Rao@Example.COM ", NEW_MOBILE, PASSWORD);
        when(otpService.isMobileVerifiedForRegistration(NEW_MOBILE)).thenReturn(true);
        when(passwordEncoder.encode(PASSWORD)).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        userService.register(messy);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("neha.rao@example.com");
        assertThat(saved.getValue().getFirstName()).isEqualTo("Neha");
        assertThat(saved.getValue().getMiddleName()).isNull();          // blank middle name stored as null
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("hashed").isNotEqualTo(PASSWORD);
    }

    // ---------- more password login ----------

    @Test
    void login_disabledUser_isRefusedLikeWrongPassword() {
        user.setStatus(UserStatus.DISABLED);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.login(new LoginRequest(EMAIL, PASSWORD)))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void login_afterLockHasExpired_isAllowed() {
        user.setLockedUntil(LocalDateTime.now().minusMinutes(1));   // lock time already passed
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(PASSWORD, "hashed")).thenReturn(true);
        when(tokenService.createAccessToken(user)).thenReturn("access-token");
        when(refreshTokenService.create(user)).thenReturn("refresh-token");

        userService.login(new LoginRequest(EMAIL, PASSWORD));

        assertThat(user.getLockedUntil()).isNull();
    }

    // ---------- refresh and logout ----------

    @Test
    void refresh_validToken_issuesNewPair() {
        RefreshToken current = new RefreshToken();
        current.setUser(user);
        when(refreshTokenService.validateAndRevoke("old-token")).thenReturn(current);
        when(tokenService.createAccessToken(user)).thenReturn("access-token");
        when(refreshTokenService.create(user)).thenReturn("new-token");

        LoginResult result = userService.refresh("old-token");

        assertThat(result.refreshToken()).isEqualTo("new-token");
        assertThat(result.response().accessToken()).isEqualTo("access-token");
    }

    @Test
    void refresh_disabledUser_isRefused() {
        user.setStatus(UserStatus.DISABLED);
        RefreshToken current = new RefreshToken();
        current.setUser(user);
        when(refreshTokenService.validateAndRevoke("old-token")).thenReturn(current);

        assertThatThrownBy(() -> userService.refresh("old-token"))
                .isInstanceOf(InvalidRefreshTokenException.class);
        verify(refreshTokenService, never()).create(any());
    }

    @Test
    void logout_revokesTheToken() {
        userService.logout("some-token");

        verify(refreshTokenService).revoke("some-token");
    }

    // ---------- verify mobile for registration ----------

    @Test
    void verifyMobile_alreadyRegistered_throws409AndSkipsOtp() {
        when(userRepository.existsByMobile(NEW_MOBILE)).thenReturn(true);

        assertThatThrownBy(() -> userService.verifyMobileForRegistration(new OtpCodeRequest(NEW_MOBILE, "123456")))
                .isInstanceOf(DuplicateResourceException.class);
        verify(otpService, never()).verify(anyString(), any(), anyString());
    }

    @Test
    void verifyMobile_newMobile_checksRegisterCode() {
        userService.verifyMobileForRegistration(new OtpCodeRequest(NEW_MOBILE, "123456"));

        verify(otpService).verify(NEW_MOBILE, OtpPurpose.REGISTER, "123456");
    }
}