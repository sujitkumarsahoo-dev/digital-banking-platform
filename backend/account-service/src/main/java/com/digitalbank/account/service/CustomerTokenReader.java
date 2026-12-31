package com.digitalbank.account.service;

import com.digitalbank.account.exception.CustomerTokenException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

/** Finds out which customer another service is acting for, from the X-User-Token header. */
@Component
@RequiredArgsConstructor
public class CustomerTokenReader {

    private final JwtDecoder jwtDecoder;

    /** We check the token ourselves and never simply trust an id sent by the other service. */
    public Long customerId(String token) {
        if (token == null || token.isBlank()) {
            throw new CustomerTokenException();
        }
        Jwt jwt = decode(token);
        if (!"CUSTOMER".equals(jwt.getClaimAsString("role"))) {
            throw new CustomerTokenException();
        }
        return Long.valueOf(jwt.getSubject());
    }

    /** Checks the signature and the expiry time. */
    private Jwt decode(String token) {
        try {
            return jwtDecoder.decode(token);
        } catch (JwtException ex) {
            throw new CustomerTokenException();
        }
    }
}