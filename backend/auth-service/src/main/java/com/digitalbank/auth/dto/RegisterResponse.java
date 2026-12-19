package com.digitalbank.auth.dto;

import com.digitalbank.auth.entity.Role;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.entity.UserStatus;

import java.time.LocalDateTime;

public record RegisterResponse(
        Long id,
        String firstName,
        String middleName,
        String lastName,
        String email,
        String mobile,
        Role role,
        UserStatus status,
        LocalDateTime createdAt
) {
    public static RegisterResponse from(User user) {
        return new RegisterResponse(user.getId(), user.getFirstName(), user.getMiddleName(), user.getLastName(),
                user.getEmail(), user.getMobile(), user.getRole(), user.getStatus(), user.getCreatedAt());
    }
}