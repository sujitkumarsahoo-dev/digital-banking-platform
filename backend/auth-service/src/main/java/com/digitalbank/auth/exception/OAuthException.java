package com.digitalbank.auth.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Errors of the token endpoint. The error codes come from the OAuth2 standard. */
@Getter
public class OAuthException extends RuntimeException {

    private final HttpStatus status;
    private final String error;

    private OAuthException(HttpStatus status, String error, String message) {
        super(message);
        this.status = status;
        this.error = error;
    }

    public static OAuthException invalidClient() {
        return new OAuthException(HttpStatus.UNAUTHORIZED, "invalid_client", "Unknown client or wrong secret.");
    }

    public static OAuthException unsupportedGrantType() {
        return new OAuthException(HttpStatus.BAD_REQUEST, "unsupported_grant_type",
                "Only client_credentials is supported.");
    }

    public static OAuthException invalidScope() {
        return new OAuthException(HttpStatus.BAD_REQUEST, "invalid_scope",
                "This client may not use the requested scope.");
    }
}