package com.digitalbank.account.controller;

import com.digitalbank.account.config.SecurityConfig;
import com.digitalbank.account.dto.CheckerDecisionRequest;
import com.digitalbank.account.dto.MakerDecisionRequest;
import com.digitalbank.account.entity.CheckerDecision;
import com.digitalbank.account.entity.MakerDecision;
import com.digitalbank.account.entity.ReviewStage;
import com.digitalbank.account.service.KycReviewService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = KycReviewController.class,
        properties = "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes")
@Import(SecurityConfig.class)
class KycReviewControllerTest {

    private static final String BASE = "/api/v1/kyc/reviews";
    private static final String SEND_TO_CHECKER = "{ \"decision\": \"SEND_TO_CHECKER\" }";
    private static final String APPROVE = "{ \"decision\": \"APPROVE\" }";

    @Autowired MockMvc mockMvc;

    @MockitoBean KycReviewService reviewService;

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject("4").claim("name", "Test Staff"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void maker_canOpenMakerQueue() throws Exception {
        when(reviewService.queue(ReviewStage.MAKER)).thenReturn(List.of());

        mockMvc.perform(get(BASE).param("stage", "MAKER").with(as("KYC_MAKER")))
                .andExpect(status().isOk());
    }

    @Test
    void maker_cannotOpenCheckerQueue() throws Exception {
        mockMvc.perform(get(BASE).param("stage", "CHECKER").with(as("KYC_MAKER")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(reviewService);
    }

    @Test
    void customer_cannotOpenAnApplication() throws Exception {
        mockMvc.perform(get(BASE + "/10").with(as("CUSTOMER")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(reviewService);
    }

    @Test
    void withoutToken_returns401() throws Exception {
        mockMvc.perform(get(BASE).param("stage", "MAKER"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void makerDecision_usesIdAndNameFromTheToken() throws Exception {
        mockMvc.perform(post(BASE + "/10/maker-decision").with(as("KYC_MAKER"))
                        .contentType(MediaType.APPLICATION_JSON).content(SEND_TO_CHECKER))
                .andExpect(status().isOk());

        verify(reviewService).makerDecision(10L, 4L, "Test Staff",
                new MakerDecisionRequest(MakerDecision.SEND_TO_CHECKER, null));
    }

    @Test
    void checker_cannotMakeTheMakerDecision() throws Exception {
        mockMvc.perform(post(BASE + "/10/maker-decision").with(as("KYC_CHECKER"))
                        .contentType(MediaType.APPLICATION_JSON).content(SEND_TO_CHECKER))
                .andExpect(status().isForbidden());
        verifyNoInteractions(reviewService);
    }

    @Test
    void makerDecision_withoutDecision_returns400() throws Exception {
        mockMvc.perform(post(BASE + "/10/maker-decision").with(as("KYC_MAKER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.decision").exists());
    }

    @Test
    void checkerDecision_usesIdAndNameFromTheToken() throws Exception {
        mockMvc.perform(post(BASE + "/10/checker-decision").with(as("KYC_CHECKER"))
                        .contentType(MediaType.APPLICATION_JSON).content(APPROVE))
                .andExpect(status().isOk());

        verify(reviewService).checkerDecision(10L, 4L, "Test Staff",
                new CheckerDecisionRequest(CheckerDecision.APPROVE, null));
    }

    @Test
    void maker_cannotMakeTheCheckerDecision() throws Exception {
        mockMvc.perform(post(BASE + "/10/checker-decision").with(as("KYC_MAKER"))
                        .contentType(MediaType.APPLICATION_JSON).content(APPROVE))
                .andExpect(status().isForbidden());
        verifyNoInteractions(reviewService);
    }
}