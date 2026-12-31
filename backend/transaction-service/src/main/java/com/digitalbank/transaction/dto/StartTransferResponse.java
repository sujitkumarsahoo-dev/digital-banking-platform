package com.digitalbank.transaction.dto;

import com.digitalbank.transaction.entity.TransferRequest;

import java.math.BigDecimal;
import java.time.Instant;

/** The customer checks this before entering the code. */
public record StartTransferResponse(
        String reference,
        String fromAccount,
        String toAccount,
        String receiverName,
        BigDecimal amount,
        Instant confirmBefore,
        String message
) {
    public static StartTransferResponse from(TransferRequest transfer) {
        return new StartTransferResponse(transfer.getReference(), transfer.getFromAccount(), transfer.getToAccount(),
                transfer.getReceiverName(), transfer.getAmount(), transfer.getExpiresAt(),
                "Check the name and the amount. We have sent a code to your mobile.");
    }
}