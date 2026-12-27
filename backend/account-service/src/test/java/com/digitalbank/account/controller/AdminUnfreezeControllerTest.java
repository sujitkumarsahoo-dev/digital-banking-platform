package com.digitalbank.account.controller;

import com.digitalbank.account.config.SecurityConfig;
import com.digitalbank.account.dto.CreateUnfreezeRequest;
import com.digitalbank.account.service.UnfreezeService;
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

@WebMvcTest(controllers = AdminUnfreezeController.class,
        properties = "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes")
@Import(SecurityConfig.class)
class AdminUnfreezeControllerTest {

    private static final String REQUEST_URL = "/api/v1/admin/accounts/500100000003/unfreeze-requests";

    @Autowired MockMvc mockMvc;

    @MockitoBean UnfreezeService unfreezeService;

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject("6").claim("name", "Test Admin"))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void request_usesTheAdminFromTheToken() throws Exception {
        mockMvc.perform(post(REQUEST_URL).with(as("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{ \"reason\": \"Proof verified\" }"))
                .andExpect(status().isCreated());

        verify(unfreezeService).request("500100000003", 6L, "Test Admin",
                new CreateUnfreezeRequest("Proof verified"));
    }

    @Test
    void customer_cannotSeeUnfreezeRequests() throws Exception {
        mockMvc.perform(get("/api/v1/admin/unfreeze-requests").with(as("CUSTOMER")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(unfreezeService);
    }

    @Test
    void decision_withoutApproved_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/admin/unfreeze-requests/20/decision").with(as("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.approved").exists());
        verifyNoInteractions(unfreezeService);
    }
}