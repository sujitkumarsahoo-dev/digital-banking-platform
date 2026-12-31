package com.digitalbank.account.client;

import com.digitalbank.account.exception.OtpException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class OtpClientTest {

    private static final String PAYEE = "500100000001";

    private MockRestServiceServer authService;
    private OtpClient client;

    @BeforeEach
    void setUp() {
        OAuth2AuthorizedClient authorized = mock(OAuth2AuthorizedClient.class);
        when(authorized.getAccessToken()).thenReturn(new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, "service-token", Instant.now(), Instant.now().plusSeconds(300)));
        OAuth2AuthorizedClientManager tokenManager = mock(OAuth2AuthorizedClientManager.class);
        when(tokenManager.authorize(any())).thenReturn(authorized);

        RestClient.Builder builder = RestClient.builder().baseUrl("http://auth");
        authService = MockRestServiceServer.bindTo(builder).build();
        client = new OtpClient(builder.build(), tokenManager);
    }

    @Test
    void sendsBothTokensAndThePayee() {
        authService.expect(requestTo("http://auth/internal/otp/send"))
                .andExpect(header("Authorization", "Bearer service-token"))
                .andExpect(header("X-User-Token", "customer-token"))
                .andExpect(jsonPath("$.purpose").value("ADD_PAYEE"))
                .andExpect(jsonPath("$.context").value(PAYEE))
                .andRespond(withStatus(HttpStatus.ACCEPTED));

        client.sendPayeeCode("customer-token", PAYEE);

        authService.verify();
    }

    @Test
    void aWrongCode_keepsTheMessageForTheCustomer() {
        authService.expect(requestTo("http://auth/internal/otp/verify"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON).body("{ \"detail\": \"Invalid or expired code.\" }"));

        assertThatThrownBy(() -> client.checkPayeeCode("customer-token", PAYEE, "111111"))
                .isInstanceOfSatisfying(OtpException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST))
                .hasMessage("Invalid or expired code.");
    }

    @Test
    void authServiceBroken_says503() {
        authService.expect(requestTo("http://auth/internal/otp/send")).andRespond(withServerError());

        assertThatThrownBy(() -> client.sendPayeeCode("customer-token", PAYEE))
                .isInstanceOfSatisfying(OtpException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }
}