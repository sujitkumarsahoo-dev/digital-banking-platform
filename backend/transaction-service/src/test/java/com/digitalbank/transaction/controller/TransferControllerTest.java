package com.digitalbank.transaction.controller;

import com.digitalbank.transaction.config.SecurityConfig;
import com.digitalbank.transaction.dto.StartTransferRequest;
import com.digitalbank.transaction.service.TransferStartService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TransferController.class, properties = {
        "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes",
        "TXN_CLIENT_SECRET=only-for-tests"
})
@Import(SecurityConfig.class)
class TransferControllerTest {

    private static final String URL = "/api/v1/transactions/transfer/initiate";
    private static final String BODY = """
            { "fromAccount": "500100000003", "toAccount": "500100000001", "amount": 500.55 }
            """;

    @Autowired MockMvc mockMvc;

    @MockitoBean TransferStartService transferStartService;

    @Test
    void initiate_usesTheCustomerFromTheToken() throws Exception {
        mockMvc.perform(post(URL).with(as("CUSTOMER")).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isAccepted());

        verify(transferStartService).start(eq(3L), any(),
                eq(new StartTransferRequest("500100000003", "500100000001", new BigDecimal("500.55"))));
    }

    @Test
    void staff_cannotTransfer() throws Exception {
        mockMvc.perform(post(URL).with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(transferStartService);
    }

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject("3")).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
