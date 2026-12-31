package com.digitalbank.transaction.client;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.exception.MoneyNotMovedException;
import com.digitalbank.transaction.exception.ResultUnknownException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.core.OAuth2Error;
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
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AccountClientTest {

    private static final String URL = "http://account/internal/accounts/movements";

    private final OAuth2AuthorizedClientManager tokenManager = mock(OAuth2AuthorizedClientManager.class);
    private MockRestServiceServer accountService;
    private AccountClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://account");
        accountService = MockRestServiceServer.bindTo(builder).build();
        client = new AccountClient(builder.build(), tokenManager);
    }

    @Test
    void sendsBothTokensAndReadsTheBalance() {
        serviceTokenWorks();
        accountService.expect(requestTo(URL))
                .andExpect(header("Authorization", "Bearer service-token"))
                .andExpect(header("X-User-Token", "customer-token"))
                .andExpect(jsonPath("$.idempotencyKey").value("TXN1"))
                .andExpect(jsonPath("$.type").value("DEPOSIT"))
                .andRespond(withSuccess("""
                        { "movementId": 9, "toBalanceAfter": 2800.00, "repeated": false }
                        """, MediaType.APPLICATION_JSON));

        MovementAnswer answer = client.move(deposit(), "customer-token");

        assertThat(answer.toBalanceAfter()).isEqualByComparingTo("2800");
        accountService.verify();
    }

    @Test
    void aRefusal_keepsTheReason() {
        serviceTokenWorks();
        accountService.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_JSON).body("{ \"detail\": \"PAN is required.\" }"));

        assertThatThrownBy(() -> client.move(deposit(), "customer-token"))
                .isInstanceOf(MoneyNotMovedException.class)
                .hasMessage("PAN is required.");
    }

    @Test
    void ourTokenNotAccepted_givesTheCustomerAGeneralMessage() {
        serviceTokenWorks();
        accountService.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> client.move(deposit(), "customer-token"))
                .isInstanceOf(MoneyNotMovedException.class)
                .hasMessageContaining("temporarily unavailable");
    }

    @Test
    void aServerError_meansWeDontKnow() {
        serviceTokenWorks();
        accountService.expect(requestTo(URL)).andRespond(withServerError());

        assertThatThrownBy(() -> client.move(deposit(), "customer-token"))
                .isInstanceOf(ResultUnknownException.class);
    }

    @Test
    void noServiceToken_neverCallsAccountService() {
        when(tokenManager.authorize(any()))
                .thenThrow(new OAuth2AuthorizationException(new OAuth2Error("invalid_client")));

        assertThatThrownBy(() -> client.move(deposit(), "customer-token"))
                .isInstanceOf(MoneyNotMovedException.class);
        accountService.verify();
    }

    private void serviceTokenWorks() {
        OAuth2AuthorizedClient authorized = mock(OAuth2AuthorizedClient.class);
        when(authorized.getAccessToken()).thenReturn(new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, "service-token", Instant.now(), Instant.now().plusSeconds(300)));
        when(tokenManager.authorize(any())).thenReturn(authorized);
    }

    private BankTransaction deposit() {
        BankTransaction transaction = new BankTransaction();
        transaction.setReference("TXN1");
        transaction.setType(TransactionType.DEPOSIT);
        transaction.setToAccount("500100000003");
        transaction.setAmount(new BigDecimal("1000.00"));
        return transaction;
    }
}