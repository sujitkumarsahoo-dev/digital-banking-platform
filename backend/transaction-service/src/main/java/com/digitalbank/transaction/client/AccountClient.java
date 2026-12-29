package com.digitalbank.transaction.client;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.exception.MoneyNotMovedException;
import com.digitalbank.transaction.exception.ResultUnknownException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** All calls to account-service go through here. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountClient {

    private final RestClient accountRestClient;
    private final OAuth2AuthorizedClientManager serviceTokenManager;

    /**
     * Asks account-service to move the money.
     *
     * @throws MoneyNotMovedException when we know for sure that no money moved
     * @throws ResultUnknownException when we got no clear answer, so the money may have moved
     */
    public MovementAnswer move(BankTransaction transaction, String customerToken) {
        String serviceToken = serviceToken();
        MovementAnswer answer;
        try {
            answer = accountRestClient.post()
                    .uri("/internal/accounts/movements")
                    .headers(headers -> {
                        headers.setBearerAuth(serviceToken);
                        headers.set("X-User-Token", customerToken);
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(MovementOrder.from(transaction))
                    .retrieve()
                    .body(MovementAnswer.class);
        } catch (HttpClientErrorException ex) {
            throw refused(ex);                            // 4xx: account-service said no
        } catch (RestClientException ex) {
            throw new ResultUnknownException(ex);         // 5xx, timeout or lost connection
        }
        if (answer == null) {
            throw new ResultUnknownException(null);
        }
        return answer;
    }

    // ---------- private helpers ----------

    private String serviceToken() {
        try {
            OAuth2AuthorizedClient client = serviceTokenManager.authorize(
                    OAuth2AuthorizeRequest.withClientRegistrationId("account-service")
                            .principal("transaction-service")
                            .build());
            if (client != null) {
                return client.getAccessToken().getTokenValue();
            }
        } catch (OAuth2AuthorizationException ex) {
            log.error("Could not get a service token: {}", ex.getMessage());
        }
        throw MoneyNotMovedException.unavailable();
    }

    private MoneyNotMovedException refused(HttpClientErrorException ex) {
        if (ex.getStatusCode() == HttpStatus.UNAUTHORIZED || ex.getStatusCode() == HttpStatus.FORBIDDEN) {
            log.error("account-service did not accept our tokens: {}", ex.getStatusCode());
            return MoneyNotMovedException.unavailable();      // our problem, so the customer gets a general message
        }
        ErrorBody body = ex.getResponseBodyAs(ErrorBody.class);
        return body == null || body.detail() == null
                ? MoneyNotMovedException.unavailable()
                : new MoneyNotMovedException(body.detail());
    }

    private record ErrorBody(String detail) {
    }
}