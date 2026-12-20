package com.digitalbank.auth.service;

import com.digitalbank.auth.dto.RegisterRequest;
import com.digitalbank.auth.dto.RegisterResponse;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.exception.DuplicateResourceException;
import com.digitalbank.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.digitalbank.auth.dto.LoginRequest;
import com.digitalbank.auth.dto.LoginResponse;
import com.digitalbank.auth.entity.UserStatus;
import com.digitalbank.auth.exception.InvalidCredentialsException;
import java.util.Optional;
import com.digitalbank.auth.entity.RefreshToken;
import com.digitalbank.auth.exception.InvalidRefreshTokenException;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final RefreshTokenService refreshTokenService;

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

    @Transactional
    public LoginResult login(LoginRequest request) {
        String identifier = request.identifier().trim();
        Optional<User> found = identifier.contains("@")
                ? userRepository.findByEmail(identifier.toLowerCase())
                : userRepository.findByMobile(identifier);

        User user = found
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);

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

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}