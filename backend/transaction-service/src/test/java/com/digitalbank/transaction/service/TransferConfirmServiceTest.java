package com.digitalbank.transaction.service;

import com.digitalbank.transaction.client.OtpClient;
import com.digitalbank.transaction.dto.ConfirmTransferRequest;
import com.digitalbank.transaction.dto.StartedTransaction;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransferRequest;
import com.digitalbank.transaction.entity.TransferRequestStatus;
import com.digitalbank.transaction.exception.RequestRefusedException;
import com.digitalbank.transaction.exception.TransactionNotFoundException;
import com.digitalbank.transaction.exception.TransferExpiredException;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import com.digitalbank.transaction.repository.TransferRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferConfirmServiceTest {

    private static final Long RIYA = 3L;
    private static final String TOKEN = "customer-token";
    private static final Instant NOW = Instant.parse("2026-12-30T08:00:00Z");
    private static final ConfirmTransferRequest CONFIRM = new ConfirmTransferRequest("TXN1", "123456");

    @Mock TransferRequestRepository requests;
    @Mock BankTransactionRepository transactions;
    @Mock OtpClient otpClient;
    @Mock TransferRecorder transferRecorder;
    @Mock TransactionService transactionService;

    private TransferConfirmService service;

    @BeforeEach
    void setUp() {
        service = new TransferConfirmService(requests, transactions, otpClient, transferRecorder,
                transactionService, Clock.fixed(NOW, ZoneId.of("Asia/Kolkata")));
    }

    @Test
    void rightCode_movesTheMoney() {
        found(waiting(NOW.plusSeconds(60)));
        StartedTransaction started = new StartedTransaction(new BankTransaction(), false);
        BankTransaction done = new BankTransaction();
        when(transferRecorder.start("TXN1", RIYA)).thenReturn(started);
        when(transactionService.moveMoney(started, TOKEN)).thenReturn(done);

        assertThat(service.confirm(RIYA, TOKEN, CONFIRM)).isSameAs(done);
        verify(otpClient).checkTransferCode(TOKEN, "TXN1", "123456");
    }

    @Test
    void wrongCode_movesNothing() {
        found(waiting(NOW.plusSeconds(60)));
        codeIsRefused();

        assertThatThrownBy(() -> service.confirm(RIYA, TOKEN, CONFIRM))
                .isInstanceOf(RequestRefusedException.class)
                .hasMessage("Invalid or expired code.");
        verifyNoInteractions(transferRecorder, transactionService);
    }

    @Test
    void expiredTransfer_isRefusedBeforeTheCodeIsChecked() {
        found(waiting(NOW));

        assertThatThrownBy(() -> service.confirm(RIYA, TOKEN, CONFIRM)).isInstanceOf(TransferExpiredException.class);
        verifyNoInteractions(otpClient, transferRecorder, transactionService);
    }

    @Test
    void pressedAgainLater_showsTheFirstResult() {
        BankTransaction first = new BankTransaction();
        found(confirmed());
        when(transactions.findByReferenceAndUserId("TXN1", RIYA)).thenReturn(Optional.of(first));

        assertThat(service.confirm(RIYA, TOKEN, CONFIRM)).isSameAs(first);
        verifyNoInteractions(otpClient, transferRecorder, transactionService);
    }

    @Test
    void pressedTwiceAtOnce_theSecondAlsoShowsTheFirstResult() {
        BankTransaction first = new BankTransaction();
        when(requests.findByReferenceAndUserId("TXN1", RIYA))
                .thenReturn(Optional.of(waiting(NOW.plusSeconds(60))))    // before the code is checked
                .thenReturn(Optional.of(confirmed()));                    // the other press finished meanwhile
        codeIsRefused();
        when(transactions.findByReferenceAndUserId("TXN1", RIYA)).thenReturn(Optional.of(first));

        assertThat(service.confirm(RIYA, TOKEN, CONFIRM)).isSameAs(first);
        verifyNoInteractions(transferRecorder, transactionService);
    }

    @Test
    void someoneElsesTransfer_looksLikeNotFound() {
        when(requests.findByReferenceAndUserId("TXN1", RIYA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirm(RIYA, TOKEN, CONFIRM))
                .isInstanceOf(TransactionNotFoundException.class);
        verifyNoInteractions(otpClient, transferRecorder, transactionService);
    }

    // ---------- helpers ----------

    private void found(TransferRequest transfer) {
        when(requests.findByReferenceAndUserId("TXN1", RIYA)).thenReturn(Optional.of(transfer));
    }

    private void codeIsRefused() {
        doThrow(new RequestRefusedException(HttpStatus.BAD_REQUEST, "Invalid or expired code."))
                .when(otpClient).checkTransferCode(TOKEN, "TXN1", "123456");
    }

    private TransferRequest waiting(Instant expiresAt) {
        TransferRequest transfer = new TransferRequest();
        transfer.setStatus(TransferRequestStatus.WAITING);
        transfer.setExpiresAt(expiresAt);
        return transfer;
    }

    private TransferRequest confirmed() {
        TransferRequest transfer = new TransferRequest();
        transfer.setStatus(TransferRequestStatus.CONFIRMED);
        return transfer;
    }
}