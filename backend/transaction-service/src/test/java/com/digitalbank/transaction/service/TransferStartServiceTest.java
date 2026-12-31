package com.digitalbank.transaction.service;

import com.digitalbank.transaction.client.OtpClient;
import com.digitalbank.transaction.client.TransferCheck;
import com.digitalbank.transaction.client.TransferCheckAnswer;
import com.digitalbank.transaction.client.TransferCheckClient;
import com.digitalbank.transaction.config.TransferProperties;
import com.digitalbank.transaction.dto.StartTransferRequest;
import com.digitalbank.transaction.dto.StartTransferResponse;
import com.digitalbank.transaction.entity.TransferRequest;
import com.digitalbank.transaction.entity.TransferRequestStatus;
import com.digitalbank.transaction.exception.LimitExceededException;
import com.digitalbank.transaction.exception.RequestRefusedException;
import com.digitalbank.transaction.repository.TransferRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferStartServiceTest {

    private static final Long RIYA = 3L;
    private static final Long AMIT = 2L;
    private static final String TOKEN = "customer-token";
    private static final BigDecimal AMOUNT = new BigDecimal("500");
    private static final StartTransferRequest REQUEST =
            new StartTransferRequest("500100000003", "500100000001", AMOUNT);
    private static final TransferCheck CHECK = new TransferCheck("500100000003", "500100000001", AMOUNT);
    private static final TransferCheckAnswer NEW_RECEIVER =
            new TransferCheckAnswer("A*** P****", false, AMIT, "R*** S*****");
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-30T08:00:00Z"), ZoneId.of("Asia/Kolkata"));

    @Mock TransferCheckClient transferCheckClient;
    @Mock TransferLimits limits;
    @Mock TransferRequestRepository repository;
    @Mock OtpClient otpClient;

    private TransferStartService service;

    @BeforeEach
    void setUp() {
        TransferProperties properties = new TransferProperties(new BigDecimal("50000"),
                new BigDecimal("100000"), new BigDecimal("10000"), 5);
        service = new TransferStartService(transferCheckClient, limits, repository, otpClient, properties, CLOCK);
    }

    @Test
    void goodTransfer_isSavedAndTheCodeIsTiedToIt() {
        when(transferCheckClient.check(TOKEN, CHECK)).thenReturn(NEW_RECEIVER);
        when(repository.save(any(TransferRequest.class))).thenAnswer(call -> call.getArgument(0));

        StartTransferResponse response = service.start(RIYA, TOKEN, REQUEST);

        ArgumentCaptor<TransferRequest> captor = ArgumentCaptor.forClass(TransferRequest.class);
        verify(repository).save(captor.capture());
        TransferRequest saved = captor.getValue();
        assertThat(saved.getStatus()).isEqualTo(TransferRequestStatus.WAITING);
        assertThat(saved.isTrusted()).isFalse();
        assertThat(saved.getReceiverUserId()).isEqualTo(AMIT);
        assertThat(saved.getSenderName()).isEqualTo("R*** S*****");
        assertThat(saved.getExpiresAt()).isEqualTo(Instant.parse("2026-12-30T08:05:00Z"));

        assertThat(response.receiverName()).isEqualTo("A*** P****");
        assertThat(response.reference()).startsWith("TXN20261230");
        verify(limits).check(RIYA, AMOUNT, false);
        verify(otpClient).sendTransferCode(TOKEN, response.reference());
    }

    @Test
    void overTheLimit_sendsNoCode() {
        when(transferCheckClient.check(TOKEN, CHECK)).thenReturn(NEW_RECEIVER);
        doThrow(new LimitExceededException("too much")).when(limits).check(RIYA, AMOUNT, false);

        assertThatThrownBy(() -> service.start(RIYA, TOKEN, REQUEST)).isInstanceOf(LimitExceededException.class);
        verifyNoInteractions(repository, otpClient);
    }

    @Test
    void refusedByAccountService_sendsNoCode() {
        when(transferCheckClient.check(TOKEN, CHECK))
                .thenThrow(new RequestRefusedException(HttpStatus.NOT_FOUND, "Receiver account not found."));

        assertThatThrownBy(() -> service.start(RIYA, TOKEN, REQUEST)).isInstanceOf(RequestRefusedException.class);
        verifyNoInteractions(limits, repository, otpClient);
    }
}