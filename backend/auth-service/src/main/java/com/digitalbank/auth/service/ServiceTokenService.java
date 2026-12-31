package com.digitalbank.auth.service;

import com.digitalbank.auth.dto.ServiceTokenResponse;
import com.digitalbank.auth.entity.ServiceClient;
import com.digitalbank.auth.exception.OAuthException;
import com.digitalbank.auth.repository.ServiceClientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Gives our own services a short-lived token (OAuth2 client credentials). */
@Service
@RequiredArgsConstructor
public class ServiceTokenService {

    private final ServiceClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Transactional(readOnly = true)
    public ServiceTokenResponse issue(String clientId, String secret, String requestedScope) {
        // One answer for "unknown", "disabled" and "wrong secret", so nobody learns which clients exist.
        ServiceClient client = clientRepository.findByClientIdAndEnabledTrue(clientId)
                .filter(found -> passwordEncoder.matches(secret, found.getSecretHash()))
                .orElseThrow(OAuthException::invalidClient);

        String scope = String.join(" ", grantedScopes(client, requestedScope));
        return new ServiceTokenResponse(
                tokenService.createServiceToken(client.getClientId(), scope),
                "Bearer",
                tokenService.serviceTokenSeconds(),
                scope);
    }

    /** No scope asked for = everything this client is allowed. Never more than that. */
    private Set<String> grantedScopes(ServiceClient client, String requestedScope) {
        Set<String> allowed = split(client.getScopes());
        if (requestedScope == null || requestedScope.isBlank()) {
            return allowed;
        }
        Set<String> requested = split(requestedScope);
        if (!allowed.containsAll(requested)) {
            throw OAuthException.invalidScope();
        }
        return requested;
    }

    private Set<String> split(String scopes) {
        return new LinkedHashSet<>(List.of(scopes.trim().split("\\s+")));
    }
}