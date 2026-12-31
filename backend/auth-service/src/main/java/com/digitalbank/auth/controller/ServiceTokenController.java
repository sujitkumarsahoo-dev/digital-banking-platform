package com.digitalbank.auth.controller;

import com.digitalbank.auth.dto.ServiceTokenResponse;
import com.digitalbank.auth.exception.OAuthException;
import com.digitalbank.auth.service.ServiceTokenService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

/** For our own services only. The gateway has no route to this path. */
@RestController
@RequiredArgsConstructor
@Tag(name = "Service tokens", description = "OAuth2 client credentials for service-to-service calls")
public class ServiceTokenController {

    private static final String BASIC = "Basic ";

    private final ServiceTokenService serviceTokenService;

    @PostMapping(path = "/oauth2/token", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ServiceTokenResponse token(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(name = "grant_type", required = false) String grantType,
            @RequestParam(name = "scope", required = false) String scope) {
        if (!"client_credentials".equals(grantType)) {
            throw OAuthException.unsupportedGrantType();
        }
        String[] client = readBasicHeader(authorization);
        return serviceTokenService.issue(client[0], client[1], scope);
    }

    /** OAuth2 has its own error format, so these errors don't go to the GlobalExceptionHandler. */
    @ExceptionHandler(OAuthException.class)
    public ResponseEntity<Map<String, String>> handleOAuthError(OAuthException ex) {
        ResponseEntity.BodyBuilder response = ResponseEntity.status(ex.getStatus());
        if (ex.getStatus() == HttpStatus.UNAUTHORIZED) {
            response.header(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"service-clients\"");
        }
        return response.body(Map.of("error", ex.getError(), "error_description", ex.getMessage()));
    }

    /** "Basic base64(clientId:secret)" becomes [clientId, secret]. */
    private String[] readBasicHeader(String header) {
        if (header == null || !header.regionMatches(true, 0, BASIC, 0, BASIC.length())) {
            throw OAuthException.invalidClient();
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(header.substring(BASIC.length()).trim());
            String[] parts = new String(decoded, StandardCharsets.UTF_8).split(":", 2);
            if (parts.length != 2) {
                throw OAuthException.invalidClient();
            }
            return new String[]{
                    URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                    URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
            };
        } catch (IllegalArgumentException notBase64) {
            throw OAuthException.invalidClient();
        }
    }
}