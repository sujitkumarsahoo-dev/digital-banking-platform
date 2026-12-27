package com.digitalbank.account.controller;

import com.digitalbank.account.config.SecurityConfig;
import com.digitalbank.account.dto.FreezeRequest;
import com.digitalbank.account.entity.FreezeReason;
import com.digitalbank.account.service.AdminAccountService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminAccountController.class,
        properties = "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes")
@Import(SecurityConfig.class)
class AdminAccountControllerTest {

    private static final String BASE = "/api/v1/admin/accounts";

    @Autowired MockMvc mockMvc;

    @MockitoBean AdminAccountService adminAccountService;

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject("6").claim("name", "Test Admin"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void admin_canListAccounts_withDefaultPaging() throws Exception {
        mockMvc.perform(get(BASE).with(as("ADMIN")))
                .andExpect(status().isOk());

        verify(adminAccountService).list(0, 20);
    }

    @Test
    void customer_cannotListAccounts() throws Exception {
        mockMvc.perform(get(BASE).with(as("CUSTOMER")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(adminAccountService);
    }

    @Test
    void freeze_usesTheAdminFromTheToken() throws Exception {
        mockMvc.perform(post(BASE + "/500100000003/freeze").with(as("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{ \"reason\": \"KYC_ISSUE\" }"))
                .andExpect(status().isOk());

        verify(adminAccountService).freeze("500100000003", 6L, "Test Admin",
                new FreezeRequest(FreezeReason.KYC_ISSUE, null));
    }

    @Test
    void freeze_withoutReason_returns400() throws Exception {
        mockMvc.perform(post(BASE + "/500100000003/freeze").with(as("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reason").exists());
        verifyNoInteractions(adminAccountService);
    }
}