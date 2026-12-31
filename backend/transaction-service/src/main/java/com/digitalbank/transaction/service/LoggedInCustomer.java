package com.digitalbank.transaction.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** Reads the token that Spring Security has already checked for this request. */
final class LoggedInCustomer {

    private LoggedInCustomer() {
    }

    /** Null when the token has no email. */
    static String email() {
        Authentication login = SecurityContextHolder.getContext().getAuthentication();
        return login != null && login.getPrincipal() instanceof Jwt jwt ? jwt.getClaimAsString("email") : null;
    }
}