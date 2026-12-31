package com.digitalbank.auth.controller;

import com.digitalbank.auth.config.JwtConfig;
import com.digitalbank.auth.config.SecurityConfig;
import com.digitalbank.auth.entity.OtpPurpose;
import com.digitalbank.auth.exception.InvalidOtpException;
import com.digitalbank.auth.service.ApprovalOtpService;
import com.digitalbank.auth.service.CustomerTokenReader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = InternalOtpController.class,
        properties = "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes")
@Import({SecurityConfig.class, JwtConfig.class})
class InternalOtpControllerTest {

    private static final String SEND = "{ \"purpose\": \"ADD_PAYEE\", \"context\": \"500100000001\" }";
    private static final String VERIFY =
            "{ \"purpose\": \"ADD_PAYEE\", \"context\": \"500100000001\", \"code\": \"123456\" }";

    @Autowired MockMvc mockMvc;

    @MockitoBean ApprovalOtpService approvalOtpService;
    @MockitoBean CustomerTokenReader customerTokenReader;

    @Test
    void ourService_canSendACode() throws Exception {
        when(customerTokenReader.customerId("customer-token")).thenReturn(3L);

        mockMvc.perform(post("/internal/otp/send").with(serviceWith("otp.manage"))
                        .header("X-User-Token", "customer-token")
                        .contentType(MediaType.APPLICATION_JSON).content(SEND))
                .andExpect(status().isAccepted());

        verify(approvalOtpService).send(3L, OtpPurpose.ADD_PAYEE, "500100000001");
    }

    @Test
    void wrongCode_returns400() throws Exception {
        when(customerTokenReader.customerId("customer-token")).thenReturn(3L);
        doThrow(new InvalidOtpException()).when(approvalOtpService)
                .verify(3L, OtpPurpose.ADD_PAYEE, "500100000001", "123456");

        mockMvc.perform(post("/internal/otp/verify").with(serviceWith("otp.manage"))
                        .header("X-User-Token", "customer-token")
                        .contentType(MediaType.APPLICATION_JSON).content(VERIFY))
                .andExpect(status().isBadRequest());
    }

    @Test
    void codeMustHaveSixDigits() throws Exception {
        mockMvc.perform(post("/internal/otp/verify").with(serviceWith("otp.manage"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"purpose\": \"ADD_PAYEE\", \"context\": \"1\", \"code\": \"12\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.code").exists());
        verifyNoInteractions(approvalOtpService);
    }

    @Test
    void anotherScope_isForbidden() throws Exception {
        mockMvc.perform(post("/internal/otp/send").with(serviceWith("accounts.transfer"))
                        .contentType(MediaType.APPLICATION_JSON).content(SEND))
                .andExpect(status().isForbidden());
        verifyNoInteractions(approvalOtpService);
    }

    @Test
    void noToken_returns401() throws Exception {
        mockMvc.perform(post("/internal/otp/send").contentType(MediaType.APPLICATION_JSON).content(SEND))
                .andExpect(status().isUnauthorized());
    }

    private RequestPostProcessor serviceWith(String scope) {
        return jwt().authorities(new SimpleGrantedAuthority("SCOPE_" + scope));
    }
}

