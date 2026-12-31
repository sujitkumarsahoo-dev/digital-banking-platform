package com.digitalbank.transaction.client;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionType;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OutcomeClientTest {

    private static final Instant DEADLINE = Instant.parse("2026-12-31T08:05:00Z");

    @Test
    void asksWithOurOwnTokenOnly() {
        OAuth2AuthorizedClient authorized = mock(OAuth2AuthorizedClient.class);
        when(authorized.getAccessToken()).thenReturn(new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, "service-token", Instant.now(), Instant.now().plusSeconds(300)));
        OAuth2AuthorizedClientManager tokenManager = mock(OAuth2AuthorizedClientManager.class);
        when(tokenManager.authorize(any())).thenReturn(authorized);
        RestClient.Builder builder = RestClient.builder().baseUrl("http://account");
        MockRestServiceServer accountService = MockRestServiceServer.bindTo(builder).build();
        accountService.expect(requestTo("http://account/internal/accounts/movements/outcome"))
                .andExpect(header("Authorization", "Bearer service-token"))
                .andExpect(headerDoesNotExist("X-User-Token"))
                .andExpect(jsonPath("$.idempotencyKey").value("TXN1"))
                .andExpect(jsonPath("$.fromAccount").value("500100000003"))
                .andRespond(withSuccess("""
                        { "state": "MOVED", "fromBalanceAfter": 4500.00 }
                        """, MediaType.APPLICATION_JSON));

        OutcomeAnswer answer = new OutcomeClient(new InternalCaller(tokenManager), builder.build()).ask(withdrawal());

        assertThat(answer.state()).isEqualTo(OutcomeAnswer.State.MOVED);
        assertThat(answer.fromBalanceAfter()).isEqualByComparingTo("4500");
        accountService.verify();
    }

    @Test
    void theDeadlineIsSentWithTheOrder() {
        assertThat(MovementOrder.from(withdrawal()).deadline()).isEqualTo(DEADLINE);
    }

    private BankTransaction withdrawal() {
        BankTransaction transaction = new BankTransaction();
        transaction.setReference("TXN1");
        transaction.setType(TransactionType.WITHDRAWAL);
        transaction.setFromAccount("500100000003");
        transaction.setAmount(new BigDecimal("500"));
        transaction.setDeadline(DEADLINE);
        return transaction;
    }
}