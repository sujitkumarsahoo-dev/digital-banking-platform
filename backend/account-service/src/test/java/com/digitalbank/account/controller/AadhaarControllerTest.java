package com.digitalbank.account.controller;

import com.digitalbank.account.config.SecurityConfig;
import com.digitalbank.account.service.AadhaarOtpService;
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

@WebMvcTest(controllers = AadhaarController.class,
        properties = "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes")
@Import(SecurityConfig.class)
class AadhaarControllerTest {

    private static final String BASE = "/api/v1/kyc/aadhaar";

    @Autowired MockMvc mockMvc;

    @MockitoBean AadhaarOtpService aadhaarOtpService;

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject("2")).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void customer_canVerifyTheCode() throws Exception {
        mockMvc.perform(post(BASE + "/verify").with(as("CUSTOMER")).contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"aadhaarNumber\": \"234567890123\", \"code\": \"123456\" }"))
                .andExpect(status().isNoContent());

        verify(aadhaarOtpService).verify(2L, "234567890123", "123456");
    }

    @Test
    void sendCode_withAShortAadhaar_returns400() throws Exception {
        mockMvc.perform(post(BASE + "/otp").with(as("CUSTOMER")).contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"aadhaarNumber\": \"12345\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.aadhaarNumber").exists());
        verifyNoInteractions(aadhaarOtpService);
    }

    @Test
    void staff_cannotAskForACode() throws Exception {
        mockMvc.perform(post(BASE + "/otp").with(as("KYC_MAKER")).contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"aadhaarNumber\": \"234567890123\" }"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(aadhaarOtpService);
    }
}