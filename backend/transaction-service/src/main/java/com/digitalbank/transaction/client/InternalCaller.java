package com.digitalbank.transaction.client;

import com.digitalbank.transaction.exception.RequestRefusedException;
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

import java.util.function.Function;

/** For calls that move no money. Moving money needs more care, so AccountClient does that itself. */
@Slf4j
@Component
@RequiredArgsConstructor
public class InternalCaller {

    private final OAuth2AuthorizedClientManager serviceTokenManager;

    /** registrationId = the name under spring.security.oauth2.client.registration in application.yml. */
    public <T> T post(RestClient client, String registrationId, String path, String customerToken,
                      Object body, Class<T> answerType) {
        T answer = call(client, registrationId, path, customerToken, body, response -> response.body(answerType));
        if (answer == null) {
            throw RequestRefusedException.unavailable();
        }
        return answer;
    }

    /** For calls that return nothing. */
    public void send(RestClient client, String registrationId, String path, String customerToken, Object body) {
        call(client, registrationId, path, customerToken, body, RestClient.ResponseSpec::toBodilessEntity);
    }

    // ---------- private helpers ----------

    private <T> T call(RestClient client, String registrationId, String path, String customerToken,
                       Object body, Function<RestClient.ResponseSpec, T> read) {
        String serviceToken = serviceToken(registrationId);
        try {
            return read.apply(client.post()
                    .uri(path)
                    .headers(headers -> {
                        headers.setBearerAuth(serviceToken);
                        if (customerToken != null) {              // the repair job has no customer
                            headers.set("X-User-Token", customerToken);
                        }
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve());
        } catch (HttpClientErrorException ex) {
            throw refused(path, ex);
        } catch (RestClientException ex) {
            log.error("No answer from {}: {}", path, ex.getMessage());
            throw RequestRefusedException.unavailable();
        }
    }

    private String serviceToken(String registrationId) {
        try {
            OAuth2AuthorizedClient client = serviceTokenManager.authorize(
                    OAuth2AuthorizeRequest.withClientRegistrationId(registrationId)
                            .principal("transaction-service")
                            .build());
            if (client != null) {
                return client.getAccessToken().getTokenValue();
            }
        } catch (OAuth2AuthorizationException ex) {
            log.error("Could not get a service token for {}: {}", registrationId, ex.getMessage());
        }
        throw RequestRefusedException.unavailable();
    }

    /** 401 and 403 mean something is wrong between our services, so the customer gets a general message. */
    private RequestRefusedException refused(String path, HttpClientErrorException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status != null && status != HttpStatus.UNAUTHORIZED && status != HttpStatus.FORBIDDEN) {
            ErrorBody body = ex.getResponseBodyAs(ErrorBody.class);
            if (body != null && body.detail() != null) {
                return new RequestRefusedException(status, body.detail());
            }
        }
        log.error("{} refused our request: {}", path, ex.getStatusCode());
        return RequestRefusedException.unavailable();
    }

    private record ErrorBody(String detail) {
    }
}