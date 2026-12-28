package com.digitalbank.account.controller;

import com.digitalbank.account.config.SecurityConfig;
import com.digitalbank.account.dto.OverrideCheckRequest;
import com.digitalbank.account.service.KycCheckService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = KycCheckController.class,
        properties = "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes")
@Import(SecurityConfig.class)
class KycCheckControllerTest {

    private static final String URL = "/api/v1/kyc/reviews/10/checks/PAN_FORMAT/override";
    private static final String BODY = "{ \"passed\": true, \"reason\": \"Form 60 seen\" }";

    @Autowired MockMvc mockMvc;

    @MockitoBean KycCheckService checkService;

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject("4").claim("name", "Test Staff"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void maker_canOverrideACheck() throws Exception {
        mockMvc.perform(post(URL).with(as("KYC_MAKER"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());

        verify(checkService).override(10L, "PAN_FORMAT", 4L, "Test Staff",
                new OverrideCheckRequest(true, "Form 60 seen"));
    }

    @Test
    void checker_cannotOverrideACheck() throws Exception {
        mockMvc.perform(post(URL).with(as("KYC_CHECKER"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(checkService);
    }

    @Test
    void override_withoutReason_returns400() throws Exception {
        mockMvc.perform(post(URL).with(as("KYC_MAKER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{ \"passed\": true }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reason").exists());
        verifyNoInteractions(checkService);
    }
}