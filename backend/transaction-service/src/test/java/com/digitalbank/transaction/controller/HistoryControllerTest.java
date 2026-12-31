package com.digitalbank.transaction.controller;

import com.digitalbank.transaction.config.SecurityConfig;
import com.digitalbank.transaction.dto.HistoryFilter;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.exception.TransactionNotFoundException;
import com.digitalbank.transaction.service.HistoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = HistoryController.class, properties = {
        "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes",
        "TXN_CLIENT_SECRET=only-for-tests"
})
@Import(SecurityConfig.class)
class HistoryControllerTest {

    private static final String URL = "/api/v1/transactions";

    @Autowired MockMvc mockMvc;

    @MockitoBean HistoryService historyService;

    @Test
    void filtersFromTheUrl_reachTheService() throws Exception {
        mockMvc.perform(get(URL).with(as("CUSTOMER"))
                        .param("accountNumber", "500100000003").param("type", "DEPOSIT")
                        .param("from", "2026-12-01").param("to", "2026-12-10").param("page", "1"))
                .andExpect(status().isOk());

        verify(historyService).search(3L, new HistoryFilter("500100000003", TransactionType.DEPOSIT,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 10)), 1);
    }

    @Test
    void wrongType_returns400WithAClearMessage() throws Exception {
        mockMvc.perform(get(URL).with(as("CUSTOMER")).param("type", "ABC"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("The value of 'type' is not valid."));
        verifyNoInteractions(historyService);
    }

    @Test
    void unknownReference_returns404() throws Exception {
        when(historyService.getMine(3L, "TXN9")).thenThrow(new TransactionNotFoundException());

        mockMvc.perform(get(URL + "/TXN9").with(as("CUSTOMER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void staff_cannotUseTheCustomerHistory() throws Exception {
        mockMvc.perform(get(URL).with(as("ADMIN")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(historyService);
    }

    @Test
    void notLoggedIn_returns401() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject("3")).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}