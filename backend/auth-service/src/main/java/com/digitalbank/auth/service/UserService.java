package com.digitalbank.auth.service;

import com.digitalbank.auth.dto.*;
import com.digitalbank.auth.entity.OtpPurpose;
import com.digitalbank.auth.entity.RefreshToken;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.entity.UserStatus;
import com.digitalbank.auth.event.AccountLockedEvent;
import com.digitalbank.auth.exception.*;
import com.digitalbank.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final RefreshTokenService refreshTokenService;
    private final OtpService otpService;
    private final ApplicationEventPublisher eventPublisher;


    @Value("${app.security.max-failed-logins}")
    private int maxFailedLogins;

    @Value("${app.security.lock-hours}")
    private long lockHours;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByMobile(request.mobile())) {
            throw new DuplicateResourceException("An account already exists. Please sign in.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email already in use. Sign in or use a different email.");
        }
        if (!otpService.isMobileVerifiedForRegistration(request.mobile())) {
            throw new MobileNotVerifiedException();
        }

        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setMiddleName(isBlank(request.middleName()) ? null : request.middleName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(email);
        user.setMobile(request.mobile());
        user.setPasswordHash(passwordEncoder.encode(request.password()));

        return RegisterResponse.from(userRepository.save(user));
    }

    @Transactional(noRollbackFor = {InvalidCredentialsException.class, AccountLockedException.class})
    public LoginResult login(LoginRequest request) {
        User user = findActiveUser(normalize(request.identifier()))
                .orElseThrow(InvalidCredentialsException::new);

        if (isLocked(user)) {
            throw new AccountLockedException();
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            recordFailedAttempt(user);   // always throws
        }
        return completeLogin(user);
    }

    @Transactional(noRollbackFor = {InvalidOtpException.class, AccountLockedException.class})
    public LoginResult loginWithOtp(OtpCodeRequest request) {
        String identifier = normalize(request.identifier());
        User user = findActiveUser(identifier).orElseThrow(InvalidOtpException::new);

        if (isLocked(user)) {
            throw new AccountLockedException();
        }
        otpService.verify(identifier, OtpPurpose.LOGIN, request.code());
        return completeLogin(user);
    }

    @Transactional(noRollbackFor = InvalidOtpException.class)
    public void unlock(OtpCodeRequest request) {
        String identifier = normalize(request.identifier());
        User user = findActiveUser(identifier).orElseThrow(InvalidOtpException::new);

        otpService.verify(identifier, OtpPurpose.UNLOCK, request.code());

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
    }

    @Transactional(readOnly = true)
    public RegisterResponse getProfile(Long userId) {
        return userRepository.findById(userId)
                .map(RegisterResponse::from)
                .orElseThrow(InvalidCredentialsException::new);
    }

    @Transactional(noRollbackFor = InvalidOtpException.class)
    public void verifyMobileForRegistration(OtpCodeRequest request) {
        String mobile = request.identifier().trim();
        if (userRepository.existsByMobile(mobile)) {
            throw new DuplicateResourceException("An account already exists. Please sign in.");
        }
        otpService.verify(mobile, OtpPurpose.REGISTER, request.code());
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public LoginResult refresh(String rawRefreshToken) {
        RefreshToken current = refreshTokenService.validateAndRevoke(rawRefreshToken);
        User user = current.getUser();

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new InvalidRefreshTokenException();
        }
        return issueTokens(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    // ---------- private helpers ----------

    private String normalize(String identifier) {
        return identifier.trim().toLowerCase();   // emails are stored lowercase; digits are unaffected
    }

    private Optional<User> findActiveUser(String identifier) {
        Optional<User> found = identifier.contains("@")
                ? userRepository.findByEmail(identifier)
                : userRepository.findByMobile(identifier);
        return found.filter(u -> u.getStatus() == UserStatus.ACTIVE);
    }

    private boolean isLocked(User user) {
        return user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now());
    }

    /** Successful login by any method: clear the failed-attempt counter and issue tokens. */
    private LoginResult completeLogin(User user) {
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        return issueTokens(user);
    }

    private LoginResult issueTokens(User user) {
        LoginResponse response = new LoginResponse(
                tokenService.createAccessToken(user), "Bearer", tokenService.accessTokenSeconds());
        return new LoginResult(response, refreshTokenService.create(user));
    }

    /** Adds 1 to the counter; on the limit, locks the account. Always throws. */
    private void recordFailedAttempt(User user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        if (attempts >= maxFailedLogins) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(LocalDateTime.now().plusHours(lockHours));
            eventPublisher.publishEvent(new AccountLockedEvent(user.getEmail(), user.getLockedUntil()));
            throw new AccountLockedException();
        }
        user.setFailedLoginAttempts(attempts);
        throw new InvalidCredentialsException();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}