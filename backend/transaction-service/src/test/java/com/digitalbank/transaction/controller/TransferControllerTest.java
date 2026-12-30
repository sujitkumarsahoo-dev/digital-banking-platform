package com.digitalbank.transaction.controller;

import com.digitalbank.transaction.config.SecurityConfig;
import com.digitalbank.transaction.dto.ConfirmTransferRequest;
import com.digitalbank.transaction.dto.StartTransferRequest;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.service.TransferConfirmService;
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
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TransferController.class, properties = {
        "app.jwt.secret=test-secret-that-is-definitely-longer-than-32-bytes",
        "TXN_CLIENT_SECRET=only-for-tests"
})
@Import(SecurityConfig.class)
class TransferControllerTest {

    private static final String BASE = "/api/v1/transactions/transfer";
    private static final String START = """
            { "fromAccount": "500100000003", "toAccount": "500100000001", "amount": 500.55 }
            """;
    private static final String CONFIRM = "{ \"reference\": \"TXN1\", \"code\": \"123456\" }";

    @Autowired MockMvc mockMvc;

    @MockitoBean TransferStartService transferStartService;
    @MockitoBean TransferConfirmService transferConfirmService;

    // ---------- start ----------

    @Test
    void initiate_usesTheCustomerFromTheToken() throws Exception {
        mockMvc.perform(post(BASE + "/initiate").with(as("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(START))
                .andExpect(status().isAccepted());

        verify(transferStartService).start(eq(3L), any(),
                eq(new StartTransferRequest("500100000003", "500100000001", new BigDecimal("500.55"))));
    }

    @Test
    void staff_cannotTransfer() throws Exception {
        mockMvc.perform(post(BASE + "/initiate").with(as("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(START))
                .andExpect(status().isForbidden());
        verifyNoInteractions(transferStartService);
    }

    // ---------- confirm ----------

    @Test
    void confirm_success_returns200AndNamesTheReceiver() throws Exception {
        confirmReturns(TransactionStatus.SUCCESS, null);

        mockMvc.perform(post(BASE + "/confirm").with(as("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(CONFIRM))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("₹500 was sent to A*** P****."))
                .andExpect(jsonPath("$.balanceAfter").value(4500));
    }

    @Test
    void confirm_refused_returns409WithTheReason() throws Exception {
        confirmReturns(TransactionStatus.FAILED, "Your account is frozen. Please visit a branch.");

        mockMvc.perform(post(BASE + "/confirm").with(as("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON).content(CONFIRM))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Your account is frozen. Please visit a branch."));
    }

    @Test
    void confirm_codeMustHaveSixDigits() throws Exception {
        mockMvc.perform(post(BASE + "/confirm").with(as("CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ \"reference\": \"TXN1\", \"code\": \"12\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.code").exists());
        verifyNoInteractions(transferConfirmService);
    }

    // ---------- helpers ----------

    private RequestPostProcessor as(String role) {
        return jwt().jwt(j -> j.subject("3")).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private void confirmReturns(TransactionStatus status, String reason) {
        BankTransaction transaction = new BankTransaction();
        transaction.setReference("TXN1");
        transaction.setType(TransactionType.TRANSFER);
        transaction.setFromAccount("500100000003");
        transaction.setReceiverName("A*** P****");
        transaction.setAmount(new BigDecimal("500"));
        transaction.setStatus(status);
        transaction.setFailureReason(reason);
        transaction.setFromBalanceAfter(new BigDecimal("4500"));
        when(transferConfirmService.confirm(eq(3L), any(), eq(new ConfirmTransferRequest("TXN1", "123456"))))
                .thenReturn(transaction);
    }
}