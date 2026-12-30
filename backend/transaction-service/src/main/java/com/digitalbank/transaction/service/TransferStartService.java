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
import com.digitalbank.transaction.repository.TransferRequestRepository;
import com.digitalbank.transaction.util.References;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** Checks a transfer and sends the code. Not @Transactional on purpose, because it waits for other services. */
@Service
@RequiredArgsConstructor
public class TransferStartService {

    private final TransferCheckClient transferCheckClient;
    private final TransferLimits limits;
    private final TransferRequestRepository repository;
    private final OtpClient otpClient;
    private final TransferProperties properties;
    private final Clock clock;

    public StartTransferResponse start(Long userId, String customerToken, StartTransferRequest request) {
        TransferCheckAnswer check = transferCheckClient.check(customerToken,
                new TransferCheck(request.fromAccount(), request.toAccount(), request.amount()));
        limits.check(userId, request.amount(), check.trusted());

        TransferRequest transfer = repository.save(create(userId, request, check));
        otpClient.sendTransferCode(customerToken, transfer.getReference());
        return StartTransferResponse.from(transfer);
    }

    private TransferRequest create(Long userId, StartTransferRequest request, TransferCheckAnswer check) {
        Instant now = Instant.now(clock);
        TransferRequest transfer = new TransferRequest();
        transfer.setReference(References.next(clock));
        transfer.setUserId(userId);
        transfer.setReceiverUserId(check.receiverUserId());
        transfer.setFromAccount(request.fromAccount());
        transfer.setToAccount(request.toAccount());
        transfer.setSenderName(check.senderName());
        transfer.setReceiverName(check.receiverName());
        transfer.setAmount(request.amount());
        transfer.setTrusted(check.trusted());
        transfer.setStatus(TransferRequestStatus.WAITING);
        transfer.setCreatedAt(now);
        transfer.setExpiresAt(now.plus(Duration.ofMinutes(properties.codeValidMinutes())));
        return transfer;
    }
}