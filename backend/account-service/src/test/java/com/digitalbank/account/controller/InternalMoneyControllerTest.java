package com.digitalbank.account.controller;

import com.digitalbank.account.config.SecurityConfig;
import com.digitalbank.account.dto.MoneyCommand;
import com.digitalbank.account.dto.MovementLookup;
import com.digitalbank.account.dto.MovementOutcome;
import com.digitalbank.account.service.CustomerTokenReader;
import com.digitalbank.account.service.MoneyService;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Uses real signed tokens, so it also tests how SecurityConfig reads roles and scopes. */
@WebMvcTest(controllers = InternalMoneyController.class,
        properties = "app.jwt.secret=" + InternalMoneyControllerTest.SECRET)
@Import(SecurityConfig.class)
class InternalMoneyControllerTest {

    static final String SECRET = "test-secret-that-is-definitely-longer-than-32-bytes";

    private static final String URL = "/internal/accounts/movements";
    private static final Instant DEADLINE = Instant.parse("2026-12-31T08:05:00Z");
    private static final String DEPOSIT = """
            { "idempotencyKey": "key-1", "type": "DEPOSIT", "toAccount": "500100000001", "amount": 500.55,
              "deadline": "2026-12-31T08:05:00Z" }
            """;
    private static final String LOOKUP = """
            { "idempotencyKey": "key-1", "deadline": "2026-12-31T08:05:00Z", "toAccount": "500100000001" }
            """;

    @Autowired MockMvc mockMvc;

    @MockitoBean MoneyService moneyService;
    @MockitoBean CustomerTokenReader customerTokenReader;

    // ---------- moving ----------

    @Test
    void rightScope_movesMoneyForTheCustomerInTheToken() throws Exception {
        when(customerTokenReader.customerId("customer-token")).thenReturn(3L);

        mockMvc.perform(post(URL)
                        .header("Authorization", bearer("transaction-service", "scope", "accounts.transfer"))
                        .header("X-User-Token", "customer-token")
                        .contentType(MediaType.APPLICATION_JSON).content(DEPOSIT))
                .andExpect(status().isOk());

        verify(moneyService).move(MoneyCommand
                .deposit("key-1", 3L, "500100000001", new BigDecimal("500.55"))
                .withDeadline(DEADLINE));
    }

    @Test
    void customer_cannotCallItDirectly() throws Exception {
        mockMvc.perform(post(URL)
                        .header("Authorization", bearer("3", "role", "CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(DEPOSIT))
                .andExpect(status().isForbidden());
        verifyNoInteractions(moneyService);
    }

    @Test
    void anotherScope_isForbidden() throws Exception {
        mockMvc.perform(post(URL)
                        .header("Authorization", bearer("loan-service", "scope", "accounts.read"))
                        .contentType(MediaType.APPLICATION_JSON).content(DEPOSIT))
                .andExpect(status().isForbidden());
        verifyNoInteractions(moneyService);
    }

    @Test
    void noToken_returns401() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(DEPOSIT))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(moneyService);
    }

    @Test
    void withdrawalWithAReceiver_returns400() throws Exception {
        String body = """
                { "idempotencyKey": "key-1", "type": "WITHDRAWAL", "toAccount": "500100000001", "amount": 500,
                  "deadline": "2026-12-31T08:05:00Z" }
                """;

        mockMvc.perform(post(URL)
                        .header("Authorization", bearer("transaction-service", "scope", "accounts.transfer"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(moneyService);
    }

    @Test
    void noDeadline_returns400() throws Exception {
        String body = """
                { "idempotencyKey": "key-1", "type": "DEPOSIT", "toAccount": "500100000001", "amount": 500 }
                """;

        mockMvc.perform(post(URL)
                        .header("Authorization", bearer("transaction-service", "scope", "accounts.transfer"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(moneyService);
    }

    // ---------- outcome ----------

    @Test
    void outcome_needsNoCustomerToken() throws Exception {
        when(moneyService.outcome(new MovementLookup("key-1", DEADLINE, null, "500100000001")))
                .thenReturn(MovementOutcome.notMoved(true));

        mockMvc.perform(post(URL + "/outcome")
                        .header("Authorization", bearer("transaction-service", "scope", "accounts.transfer"))
                        .contentType(MediaType.APPLICATION_JSON).content(LOOKUP))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("NOT_MOVED"));
        verifyNoInteractions(customerTokenReader);
    }

    @Test
    void outcome_isNotForCustomers() throws Exception {
        mockMvc.perform(post(URL + "/outcome")
                        .header("Authorization", bearer("3", "role", "CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(LOOKUP))
                .andExpect(status().isForbidden());
        verifyNoInteractions(moneyService);
    }

    // ---------- helpers ----------

    private String bearer(String subject, String claim, String value) {
        SecretKey key = new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(subject)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim(claim, value)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return "Bearer " + new NimbusJwtEncoder(new ImmutableSecret<>(key))
                .encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}