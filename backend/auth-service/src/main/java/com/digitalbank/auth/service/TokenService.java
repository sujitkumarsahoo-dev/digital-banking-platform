package com.digitalbank.auth.service;

import com.digitalbank.auth.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class TokenService {

    private static final String ISSUER = "digital-banking-auth";

    private final JwtEncoder jwtEncoder;

    @Value("${app.jwt.access-token-minutes}")
    private long accessTokenMinutes;

    @Value("${app.jwt.service-token-minutes}")
    private long serviceTokenMinutes;

    /** For a person: has a role, a name and an email, but no scope. */
    public String createAccessToken(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .issuedAt(now)
                .expiresAt(now.plus(accessTokenMinutes, ChronoUnit.MINUTES))
                .subject(String.valueOf(user.getId()))
                .claim("role", user.getRole().name())
                .claim("name", fullName(user))
                .claim("email", user.getEmail())
                .build();
        return sign(claims);
    }

    /** For one of our own services: has a scope, but no role. */
    public String createServiceToken(String clientId, String scope) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .issuedAt(now)
                .expiresAt(now.plus(serviceTokenMinutes, ChronoUnit.MINUTES))
                .subject(clientId)
                .claim("scope", scope)
                .build();
        return sign(claims);
    }

    public long accessTokenSeconds() {
        return accessTokenMinutes * 60;
    }

    public long serviceTokenSeconds() {
        return serviceTokenMinutes * 60;
    }

    // ---------- private helpers ----------

    private String sign(JwtClaimsSet claims) {
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /** Skips the middle name when there isn't one. */
    private String fullName(User user) {
        return Stream.of(user.getFirstName(), user.getMiddleName(), user.getLastName())
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" "));
    }
}