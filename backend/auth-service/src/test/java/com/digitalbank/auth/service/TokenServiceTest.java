package com.digitalbank.auth.service;

import com.digitalbank.auth.config.JwtConfig;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class TokenServiceTest {

    @Test
    void serviceToken_hasAScopeButNoRole_andLastsFiveMinutes() {
        JwtConfig config = new JwtConfig();
        SecretKey key = config.jwtSecretKey("test-secret-that-is-definitely-longer-than-32-bytes");
        TokenService tokenService = new TokenService(config.jwtEncoder(key));
        ReflectionTestUtils.setField(tokenService, "serviceTokenMinutes", 5L);

        String token = tokenService.createServiceToken("transaction-service", "accounts.transfer");

        Jwt jwt = config.jwtDecoder(key).decode(token);
        assertThat(jwt.getSubject()).isEqualTo("transaction-service");
        assertThat(jwt.getClaimAsString("scope")).isEqualTo("accounts.transfer");
        assertThat(jwt.hasClaim("role")).isFalse();
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(5));
    }
}