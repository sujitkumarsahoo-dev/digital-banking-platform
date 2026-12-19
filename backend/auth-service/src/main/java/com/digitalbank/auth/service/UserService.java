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

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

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

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}