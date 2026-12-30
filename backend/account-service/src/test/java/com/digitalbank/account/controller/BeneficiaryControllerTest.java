package com.digitalbank.account.controller;

import com.digitalbank.account.config.SecurityConfig;
import com.digitalbank.account.dto.AddPayeeRequest;
import com.digitalbank.account.service.BeneficiaryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = BeneficiaryController.class,
        properties = "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes")
@Import(SecurityConfig.class)
class BeneficiaryControllerTest {

    private static final String BASE = "/api/v1/beneficiaries";

    @Autowired MockMvc mockMvc;

    @MockitoBean BeneficiaryService beneficiaryService;

    @Test
    void add_usesTheCustomerFromTheToken() throws Exception {
        mockMvc.perform(post(BASE).with(as("CUSTOMER")).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "accountNumber": "500100000001", "nickname": "Amit", "code": "123456" }
                                """))
                .andExpect(status().isCreated());

        verify(beneficiaryService).add(eq(3L), any(), eq(new AddPayeeRequest("500100000001", "Amit", "123456")));
    }

    @Test
    void codeMustHaveSixDigits() throws Exception {
        mockMvc.perform(post(BASE).with(as("CUSTOMER")).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "accountNumber": "500100000001", "nickname": "Amit", "code": "12" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.code").exists());
        verifyNoInteractions(beneficiaryService);
    }

    @Test
    void staff_haveNoPayees() throws Exception {
        mockMvc.perform(get(BASE).with(as("ADMIN"))).andExpect(status().isForbidden());
        verifyNoInteractions(beneficiaryService);
    }

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject("3")).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}