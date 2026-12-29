package com.digitalbank.auth.service;

import com.digitalbank.auth.dto.ServiceTokenResponse;
import com.digitalbank.auth.entity.ServiceClient;
import com.digitalbank.auth.exception.OAuthException;
import com.digitalbank.auth.repository.ServiceClientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceTokenServiceTest {

    private static final String CLIENT = "transaction-service";

    @Mock ServiceClientRepository clientRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock TokenService tokenService;
    @InjectMocks ServiceTokenService serviceTokenService;

    @Test
    void noScopeAskedFor_givesEverythingTheClientMayDo() {
        clientExists();
        when(passwordEncoder.matches("right", "hash")).thenReturn(true);
        when(tokenService.createServiceToken(CLIENT, "accounts.transfer otp.manage")).thenReturn("token");
        when(tokenService.serviceTokenSeconds()).thenReturn(300L);

        ServiceTokenResponse response = serviceTokenService.issue(CLIENT, "right", null);

        assertThat(response.accessToken()).isEqualTo("token");
        assertThat(response.expiresIn()).isEqualTo(300);
        assertThat(response.scope()).isEqualTo("accounts.transfer otp.manage");
    }

    @Test
    void oneScopeAskedFor_givesOnlyThatOne() {
        clientExists();
        when(passwordEncoder.matches("right", "hash")).thenReturn(true);
        when(tokenService.createServiceToken(CLIENT, "otp.manage")).thenReturn("token");

        assertThat(serviceTokenService.issue(CLIENT, "right", "otp.manage").scope()).isEqualTo("otp.manage");
    }

    @Test
    void scopeThatIsNotAllowed_isRejected() {
        clientExists();
        when(passwordEncoder.matches("right", "hash")).thenReturn(true);

        assertThatThrownBy(() -> serviceTokenService.issue(CLIENT, "right", "accounts.credit"))
                .isInstanceOfSatisfying(OAuthException.class,
                        ex -> assertThat(ex.getError()).isEqualTo("invalid_scope"));
        verifyNoInteractions(tokenService);
    }

    @Test
    void wrongSecret_isRejected() {
        clientExists();
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> serviceTokenService.issue(CLIENT, "wrong", null))
                .isInstanceOfSatisfying(OAuthException.class,
                        ex -> assertThat(ex.getError()).isEqualTo("invalid_client"));
        verifyNoInteractions(tokenService);
    }

    @Test
    void unknownOrDisabledClient_getsTheSameAnswer() {
        when(clientRepository.findByClientIdAndEnabledTrue("someone-else")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceTokenService.issue("someone-else", "right", null))
                .isInstanceOfSatisfying(OAuthException.class,
                        ex -> assertThat(ex.getError()).isEqualTo("invalid_client"));
        verifyNoInteractions(tokenService);
    }

    private void clientExists() {
        ServiceClient client = new ServiceClient();
        client.setClientId(CLIENT);
        client.setSecretHash("hash");
        client.setScopes("accounts.transfer otp.manage");
        when(clientRepository.findByClientIdAndEnabledTrue(CLIENT)).thenReturn(Optional.of(client));
    }
}