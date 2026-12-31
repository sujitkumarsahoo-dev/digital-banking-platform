package com.digitalbank.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Finds out which customer another service is acting for, from the X-User-Token header. */
@Component
@RequiredArgsConstructor
public class CustomerTokenReader {

    private final JwtDecoder jwtDecoder;

    public Long customerId(String token) {
        if (token == null || token.isBlank()) {
            throw notValid();
        }
        Jwt jwt;
        try {
            jwt = jwtDecoder.decode(token);      // checks the signature and the expiry time
        } catch (JwtException ex) {
            throw notValid();
        }
        if (!"CUSTOMER".equals(jwt.getClaimAsString("role"))) {
            throw notValid();
        }
        return Long.valueOf(jwt.getSubject());
    }

    private ResponseStatusException notValid() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                "The customer token is missing, expired or not valid.");
    }
}