package com.digitalbank.auth.controller;

import com.digitalbank.auth.config.JwtConfig;
import com.digitalbank.auth.config.SecurityConfig;
import com.digitalbank.auth.dto.ServiceTokenResponse;
import com.digitalbank.auth.service.ServiceTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ServiceTokenController.class,
        properties = "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes")
@Import({SecurityConfig.class, JwtConfig.class})
class ServiceTokenControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean ServiceTokenService serviceTokenService;

    @Test
    void rightIdAndSecret_returnsAToken() throws Exception {
        when(serviceTokenService.issue("transaction-service", "secret", null))
                .thenReturn(new ServiceTokenResponse("the-token", "Bearer", 300, "accounts.transfer"));

        mockMvc.perform(post("/oauth2/token").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .header("Authorization", basic("transaction-service:secret"))
                        .param("grant_type", "client_credentials"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access_token").value("the-token"))
                .andExpect(jsonPath("$.expires_in").value(300))
                .andExpect(jsonPath("$.scope").value("accounts.transfer"));
    }

    @Test
    void noSecret_returns401() throws Exception {
        mockMvc.perform(post("/oauth2/token").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("grant_type", "client_credentials"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("invalid_client"));

        verifyNoInteractions(serviceTokenService);
    }

    @Test
    void brokenHeader_returns401() throws Exception {
        mockMvc.perform(post("/oauth2/token").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .header("Authorization", "Basic %%%")
                        .param("grant_type", "client_credentials"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("invalid_client"));
    }

    @Test
    void anotherGrantType_returns400() throws Exception {
        mockMvc.perform(post("/oauth2/token").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .header("Authorization", basic("transaction-service:secret"))
                        .param("grant_type", "password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("unsupported_grant_type"));
    }

    private String basic(String idAndSecret) {
        return "Basic " + Base64.getEncoder().encodeToString(idAndSecret.getBytes(StandardCharsets.UTF_8));
    }
}