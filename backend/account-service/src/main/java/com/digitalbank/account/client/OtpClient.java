package com.digitalbank.account.client;

import com.digitalbank.account.exception.OtpException;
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

import java.util.Map;

/** Asks auth-service to send and check codes. The code is tied to one payee account. */
@Slf4j
@Component
@RequiredArgsConstructor
public class OtpClient {

    private static final String PURPOSE = "ADD_PAYEE";

    private final RestClient authRestClient;
    private final OAuth2AuthorizedClientManager serviceTokenManager;

    public void sendPayeeCode(String customerToken, String accountNumber) {
        call("/internal/otp/send", customerToken, Map.of("purpose", PURPOSE, "context", accountNumber));
    }

    /** Throws an OtpException when the code is wrong, expired, or made for another account. */
    public void checkPayeeCode(String customerToken, String accountNumber, String code) {
        call("/internal/otp/verify", customerToken,
                Map.of("purpose", PURPOSE, "context", accountNumber, "code", code));
    }

    // ---------- private helpers ----------

    private void call(String path, String customerToken, Map<String, String> body) {
        String serviceToken = serviceToken();
        try {
            authRestClient.post()
                    .uri(path)
                    .headers(headers -> {
                        headers.setBearerAuth(serviceToken);
                        headers.set("X-User-Token", customerToken);
                    })
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException ex) {
            throw refused(ex);
        } catch (RestClientException ex) {
            log.error("auth-service did not answer: {}", ex.getMessage());
            throw OtpException.unavailable();
        }
    }

    private String serviceToken() {
        try {
            OAuth2AuthorizedClient client = serviceTokenManager.authorize(
                    OAuth2AuthorizeRequest.withClientRegistrationId("auth-service")
                            .principal("account-service")
                            .build());
            if (client != null) {
                return client.getAccessToken().getTokenValue();
            }
        } catch (OAuth2AuthorizationException ex) {
            log.error("Could not get a service token: {}", ex.getMessage());
        }
        throw OtpException.unavailable();
    }

    /** Wrong code (400) and "wait a minute" (429) are for the customer. Anything else is our own problem. */
    private OtpException refused(HttpClientErrorException ex) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == HttpStatus.BAD_REQUEST || status == HttpStatus.TOO_MANY_REQUESTS) {
            ErrorBody body = ex.getResponseBodyAs(ErrorBody.class);
            if (body != null && body.detail() != null) {
                return new OtpException(status, body.detail());
            }
        }
        log.error("auth-service refused our request: {}", ex.getStatusCode());
        return OtpException.unavailable();
    }

    private record ErrorBody(String detail) {
    }
}