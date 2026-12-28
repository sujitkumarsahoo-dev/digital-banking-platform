package com.digitalbank.account.dto;

import org.springframework.security.oauth2.jwt.Jwt;

/** The logged-in customer, read from the signed token and never from the request body. */
public record Customer(Long userId, String name, String email) {

    public static Customer from(Jwt jwt) {
        return new Customer(Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("name"), jwt.getClaimAsString("email"));
    }
}