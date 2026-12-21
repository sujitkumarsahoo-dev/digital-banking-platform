package com.digitalbank.auth.service;

import com.digitalbank.auth.dto.LoginRequest;
import com.digitalbank.auth.dto.LoginResponse;
import com.digitalbank.auth.dto.RegisterRequest;
import com.digitalbank.auth.dto.RegisterResponse;
import com.digitalbank.auth.entity.RefreshToken;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.entity.UserStatus;
import com.digitalbank.auth.exception.AccountLockedException;
import com.digitalbank.auth.exception.DuplicateResourceException;
import com.digitalbank.auth.exception.InvalidCredentialsException;
import com.digitalbank.auth.exception.InvalidRefreshTokenException;
import com.digitalbank.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.digitalbank.auth.dto.SendOtpRequest;
import com.digitalbank.auth.service.OtpDeliveryService;
import java.util.Map;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final RefreshTokenService refreshTokenService;
    private final OtpDeliveryService otpDeliveryService;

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
        String identifier = request.identifier().trim();
        Optional<User> found = identifier.contains("@")
                ? userRepository.findByEmail(identifier.toLowerCase())
                : userRepository.findByMobile(identifier);

        User user = found
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(InvalidCredentialsException::new);

        // Check the lock BEFORE the password, so a locked account can't be used to test guesses
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(LocalDateTime.now())) {
            throw new AccountLockedException();
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            recordFailedAttempt(user);   // always throws
        }

        // Successful login: clear the counter and any old lock
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);

        LoginResponse response = new LoginResponse(
                tokenService.createAccessToken(user), "Bearer", tokenService.accessTokenSeconds());
        String refreshToken = refreshTokenService.create(user);
        return new LoginResult(response, refreshToken);
    }

    @Transactional(readOnly = true)
    public RegisterResponse getProfile(Long userId) {
        return userRepository.findById(userId)
                .map(RegisterResponse::from)
                .orElseThrow(InvalidCredentialsException::new);
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public LoginResult refresh(String rawRefreshToken) {
        RefreshToken current = refreshTokenService.validateAndRevoke(rawRefreshToken);
        User user = current.getUser();

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new InvalidRefreshTokenException();
        }

        LoginResponse response = new LoginResponse(
                tokenService.createAccessToken(user), "Bearer", tokenService.accessTokenSeconds());
        return new LoginResult(response, refreshTokenService.create(user));
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    // ---------- private helpers ----------

    /** Adds 1 to the counter; on the limit, locks the account. Always throws. */
    private void recordFailedAttempt(User user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        if (attempts >= maxFailedLogins) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(LocalDateTime.now().plusHours(lockHours));
            throw new AccountLockedException();
        }
        user.setFailedLoginAttempts(attempts);
        throw new InvalidCredentialsException();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}