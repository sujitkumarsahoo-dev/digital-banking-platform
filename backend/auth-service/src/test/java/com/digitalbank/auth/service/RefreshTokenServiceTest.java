package com.digitalbank.auth.service;

import com.digitalbank.auth.entity.RefreshToken;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.exception.InvalidRefreshTokenException;
import com.digitalbank.auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private static final String RAW = "raw-token-value";

    @Mock RefreshTokenRepository refreshTokenRepository;

    @InjectMocks RefreshTokenService refreshTokenService;

    private User user;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(refreshTokenService, "refreshTokenDays", 1L);
        user = new User();
        user.setId(1L);
    }

    private RefreshToken storedToken() {
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(RefreshTokenService.hash(RAW));
        token.setExpiresAt(LocalDateTime.now().plusDays(1));
        return token;
    }

    @Test
    void create_returnsRawToken_butStoresOnlyItsHash() {
        String raw = refreshTokenService.create(user);

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(saved.capture());
        assertThat(saved.getValue().getTokenHash())
                .isEqualTo(RefreshTokenService.hash(raw))
                .isNotEqualTo(raw)
                .hasSize(64);
        assertThat(saved.getValue().getExpiresAt()).isAfter(LocalDateTime.now().plusHours(23));
    }

    @Test
    void validateAndRevoke_validToken_revokesItAndReturnsIt() {
        RefreshToken token = storedToken();
        when(refreshTokenRepository.findByTokenHash(RefreshTokenService.hash(RAW))).thenReturn(Optional.of(token));

        RefreshToken result = refreshTokenService.validateAndRevoke(RAW);

        assertThat(result).isSameAs(token);
        assertThat(token.isRevoked()).isTrue();
    }

    @Test
    void validateAndRevoke_reusedToken_revokesAllUserTokensAndThrows() {
        RefreshToken token = storedToken();
        token.setRevoked(true);   // already used once: possible theft
        when(refreshTokenRepository.findByTokenHash(RefreshTokenService.hash(RAW))).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> refreshTokenService.validateAndRevoke(RAW))
                .isInstanceOf(InvalidRefreshTokenException.class);
        verify(refreshTokenRepository).revokeAllForUser(1L);
    }

    @Test
    void validateAndRevoke_expiredToken_throwsWithoutRevokingAll() {
        RefreshToken token = storedToken();
        token.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(refreshTokenRepository.findByTokenHash(RefreshTokenService.hash(RAW))).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> refreshTokenService.validateAndRevoke(RAW))
                .isInstanceOf(InvalidRefreshTokenException.class);
        verify(refreshTokenRepository, never()).revokeAllForUser(anyLong());
    }

    @Test
    void validateAndRevoke_unknownToken_throws() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> refreshTokenService.validateAndRevoke("made-up-token"))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void revoke_unknownToken_doesNotFail() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatCode(() -> refreshTokenService.revoke("made-up-token")).doesNotThrowAnyException();
    }
}