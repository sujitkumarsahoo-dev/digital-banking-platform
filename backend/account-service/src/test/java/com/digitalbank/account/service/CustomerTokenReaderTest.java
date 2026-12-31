package com.digitalbank.account.service;

import com.digitalbank.account.exception.CustomerTokenException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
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

        assertThatThrownBy(() -> reader.customerId("token")).isInstanceOf(CustomerTokenException.class);
    }

    @Test
    void expiredOrChangedToken_isRejected() {
        when(jwtDecoder.decode("token")).thenThrow(new BadJwtException("expired"));

        assertThatThrownBy(() -> reader.customerId("token")).isInstanceOf(CustomerTokenException.class);
    }

    @Test
    void missingToken_isRejected() {
        assertThatThrownBy(() -> reader.customerId(null)).isInstanceOf(CustomerTokenException.class);
        verifyNoInteractions(jwtDecoder);
    }

    private Jwt tokenFor(String userId, String role) {
        return Jwt.withTokenValue("token").header("alg", "HS256").subject(userId).claim("role", role).build();
    }
}