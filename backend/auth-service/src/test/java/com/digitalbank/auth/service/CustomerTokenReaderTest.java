package com.digitalbank.auth.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerTokenReaderTest {

    @Mock JwtDecoder jwtDecoder;
    @InjectMocks CustomerTokenReader reader;

    @Test
    void customerToken_givesTheCustomerId() {
        when(jwtDecoder.decode("token")).thenReturn(tokenFor("3", "CUSTOMER"));

        assertThat(reader.customerId("token")).isEqualTo(3L);
    }

    @Test
    void staffToken_isRejected() {
        when(jwtDecoder.decode("token")).thenReturn(tokenFor("6", "ADMIN"));

        assertThatThrownBy(() -> reader.customerId("token")).isInstanceOf(ResponseStatusException.class);
    }

    private Jwt tokenFor(String userId, String role) {
        return Jwt.withTokenValue("token").header("alg", "HS256").subject(userId).claim("role", role).build();
    }
}