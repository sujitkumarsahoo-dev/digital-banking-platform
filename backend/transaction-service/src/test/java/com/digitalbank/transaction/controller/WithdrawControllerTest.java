package com.digitalbank.transaction.controller;

import com.digitalbank.transaction.config.SecurityConfig;
import com.digitalbank.transaction.dto.NewTransaction;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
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
class WithdrawControllerTest {

    private static final String URL = "/api/v1/transactions/withdraw";
    private static final String BODY = "{ \"accountNumber\": \"500100000003\", \"amount\": 500 }";

    @Autowired MockMvc mockMvc;

    @MockitoBean TransactionService transactionService;

    @Test
    void success_takesMoneyFromTheAccountAndShowsItsBalance() throws Exception {
        serviceReturns(TransactionStatus.SUCCESS, null);

        mockMvc.perform(post(URL).with(customer()).header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("500100000003"))
                .andExpect(jsonPath("$.balanceAfter").value(1300))
                .andExpect(jsonPath("$.message").value("₹500 was withdrawn from your account."));

        verify(transactionService).run(
                eq(NewTransaction.withdrawal(3L, "key-1", "500100000003", new BigDecimal("500"))), any());
    }

    @Test
    void notEnoughMoney_returns409WithTheReason() throws Exception {
        serviceReturns(TransactionStatus.FAILED, "Insufficient balance. You can withdraw up to ₹300.");

        mockMvc.perform(post(URL).with(customer()).header("Idempotency-Key", "key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Insufficient balance. You can withdraw up to ₹300."));
    }

    private RequestPostProcessor customer() {
        return jwt().jwt(j -> j.subject("3")).authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));
    }

    private void serviceReturns(TransactionStatus status, String reason) {
        BankTransaction transaction = new BankTransaction();
        transaction.setReference("TXN1");
        transaction.setType(TransactionType.WITHDRAWAL);
        transaction.setFromAccount("500100000003");
        transaction.setAmount(new BigDecimal("500"));
        transaction.setStatus(status);
        transaction.setFailureReason(reason);
        transaction.setFromBalanceAfter(status == TransactionStatus.SUCCESS ? new BigDecimal("1300") : null);
        transaction.setCreatedAt(Instant.now());
        when(transactionService.run(any(), any())).thenReturn(transaction);
    }
}