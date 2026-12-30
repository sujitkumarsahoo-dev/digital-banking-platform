package com.digitalbank.account.controller;

import com.digitalbank.account.config.SecurityConfig;
import com.digitalbank.account.dto.TransferCheckRequest;
import com.digitalbank.account.dto.TransferCheckResult;
import com.digitalbank.account.service.CustomerTokenReader;
import com.digitalbank.account.service.TransferCheckService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = InternalTransferController.class,
        properties = "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes")
@Import(SecurityConfig.class)
class InternalTransferControllerTest {

    private static final String URL = "/internal/accounts/transfer-check";
    private static final String BODY = """
            { "fromAccount": "500100000003", "toAccount": "500100000001", "amount": 500.55 }
            """;

    @Autowired MockMvc mockMvc;

    @MockitoBean TransferCheckService transferCheckService;
    @MockitoBean CustomerTokenReader customerTokenReader;

    @Test
    void ourService_getsBothPeopleAndTheTrust() throws Exception {
        when(customerTokenReader.customerId("customer-token")).thenReturn(3L);
        when(transferCheckService.check(3L,
                new TransferCheckRequest("500100000003", "500100000001", new BigDecimal("500.55"))))
                .thenReturn(new TransferCheckResult("A*** P****", true, 2L, "R*** S*****"));

        mockMvc.perform(post(URL)
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_accounts.transfer")))
                        .header("X-User-Token", "customer-token")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.receiverName").value("A*** P****"))
                .andExpect(jsonPath("$.trusted").value(true))
                .andExpect(jsonPath("$.receiverUserId").value(2))
                .andExpect(jsonPath("$.senderName").value("R*** S*****"));
    }

    @Test
    void customer_cannotCallItDirectly() throws Exception {
        mockMvc.perform(post(URL)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(transferCheckService);
    }
}