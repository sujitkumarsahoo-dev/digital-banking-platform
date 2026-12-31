package com.digitalbank.transaction.controller;

import com.digitalbank.transaction.config.SecurityConfig;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.service.TransactionService;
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
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TransactionController.class, properties = {
        "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes",
        "TXN_CLIENT_SECRET=only-for-tests"
})
@Import(SecurityConfig.class)
class TransactionControllerTest {

    private static final String URL = "/api/v1/transactions/deposit";
    private static final String BODY = "{ \"accountNumber\": \"500100000003\", \"amount\": 1000 }";

    @Autowired MockMvc mockMvc;

    @MockitoBean TransactionService transactionService;

    @Test
    void success_returns200WithTheNewBalance() throws Exception {
        serviceReturns(TransactionStatus.SUCCESS, null);

        mockMvc.perform(post(URL).with(as("CUSTOMER")).header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reference").value("TXN1"))
                .andExpect(jsonPath("$.balanceAfter").value(2800));
    }

    @Test
    void pending_returns202() throws Exception {
        serviceReturns(TransactionStatus.PENDING, null);

        mockMvc.perform(post(URL).with(as("CUSTOMER")).header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void failed_returns409WithTheReason() throws Exception {
        serviceReturns(TransactionStatus.FAILED, "PAN is required.");

        mockMvc.perform(post(URL).with(as("CUSTOMER")).header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("PAN is required."));
    }

    @Test
    void noIdempotencyKey_returns400() throws Exception {
        mockMvc.perform(post(URL).with(as("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(transactionService);
    }

    @Test
    void wrongAmount_returns400() throws Exception {
        mockMvc.perform(post(URL).with(as("CUSTOMER")).header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"accountNumber\": \"500100000003\", \"amount\": -5 }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());
        verifyNoInteractions(transactionService);
    }

    @Test
    void staff_cannotDeposit() throws Exception {
        mockMvc.perform(post(URL).with(as("ADMIN")).header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(transactionService);
    }

    @Test
    void notLoggedIn_returns401() throws Exception {
        mockMvc.perform(post(URL).header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject("3")).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private void serviceReturns(TransactionStatus status, String reason) {
        BankTransaction transaction = new BankTransaction();
        transaction.setReference("TXN1");
        transaction.setType(TransactionType.DEPOSIT);
        transaction.setToAccount("500100000003");
        transaction.setAmount(new BigDecimal("1000"));
        transaction.setStatus(status);
        transaction.setFailureReason(reason);
        transaction.setToBalanceAfter(status == TransactionStatus.SUCCESS ? new BigDecimal("2800") : null);
        transaction.setCreatedAt(Instant.now());
        when(transactionService.run(any(), any())).thenReturn(transaction);
    }
}