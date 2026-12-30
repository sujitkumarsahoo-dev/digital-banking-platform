package com.digitalbank.transaction.client;

import com.digitalbank.transaction.exception.RequestRefusedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class InternalCallerTest {

    private static final TransferCheck QUESTION =
            new TransferCheck("500100000003", "500100000001", new BigDecimal("500"));

    private MockRestServiceServer server;
    private RestClient restClient;
    private InternalCaller caller;

    @BeforeEach
    void setUp() {
        OAuth2AuthorizedClient authorized = mock(OAuth2AuthorizedClient.class);
        when(authorized.getAccessToken()).thenReturn(new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, "service-token", Instant.now(), Instant.now().plusSeconds(300)));
        OAuth2AuthorizedClientManager tokenManager = mock(OAuth2AuthorizedClientManager.class);
        when(tokenManager.authorize(any())).thenReturn(authorized);

        RestClient.Builder builder = RestClient.builder().baseUrl("http://account");
        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
        caller = new InternalCaller(tokenManager);
    }

    @Test
    void sendsBothTokensAndReadsTheAnswer() {
        server.expect(requestTo("http://account/check"))
                .andExpect(header("Authorization", "Bearer service-token"))
                .andExpect(header("X-User-Token", "customer-token"))
                .andRespond(withSuccess("{ \"receiverName\": \"A*** P****\", \"trusted\": true }",
                        MediaType.APPLICATION_JSON));

        TransferCheckAnswer answer = ask();

        assertThat(answer.receiverName()).isEqualTo("A*** P****");
        assertThat(answer.trusted()).isTrue();
        server.verify();
    }

    @Test
    void aRefusal_keepsItsStatusAndMessage() {
        server.expect(requestTo("http://account/check")).andRespond(withStatus(HttpStatus.NOT_FOUND)
                .contentType(MediaType.APPLICATION_JSON).body("{ \"detail\": \"Receiver account not found.\" }"));

        assertThatThrownBy(this::ask)
                .isInstanceOfSatisfying(RequestRefusedException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND))
                .hasMessage("Receiver account not found.");
    }

    @Test
    void ourTokenNotAccepted_says503() {
        server.expect(requestTo("http://account/check")).andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertUnavailable();
    }

    @Test
    void aServerError_says503() {
        server.expect(requestTo("http://account/check")).andRespond(withServerError());

        assertUnavailable();
    }

    private TransferCheckAnswer ask() {
        return caller.post(restClient, "account-service", "/check", "customer-token",
                QUESTION, TransferCheckAnswer.class);
    }

    private void assertUnavailable() {
        assertThatThrownBy(this::ask)
                .isInstanceOfSatisfying(RequestRefusedException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }
}