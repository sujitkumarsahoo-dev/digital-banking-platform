package com.digitalbank.transaction.service;

import com.digitalbank.transaction.client.OtpClient;
import com.digitalbank.transaction.dto.ConfirmTransferRequest;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransferRequest;
import com.digitalbank.transaction.entity.TransferRequestStatus;
import com.digitalbank.transaction.exception.RequestRefusedException;
import com.digitalbank.transaction.exception.TransactionNotFoundException;
import com.digitalbank.transaction.exception.TransferExpiredException;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import com.digitalbank.transaction.repository.TransferRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/** Checks the code, then moves the money. Not @Transactional on purpose, because it waits for other services. */
@Service
@RequiredArgsConstructor
public class TransferConfirmService {

    private final TransferRequestRepository requests;
    private final BankTransactionRepository transactions;
    private final OtpClient otpClient;
    private final TransferRecorder transferRecorder;
    private final TransactionService transactionService;
    private final Clock clock;

    public BankTransaction confirm(Long userId, String customerToken, ConfirmTransferRequest request) {
        String reference = request.reference();

        // Pressed again after it was done? Show the first result, and move nothing.
        Optional<BankTransaction> done = alreadyConfirmed(reference, userId);
        if (done.isPresent()) {
            return done.get();
        }

        // Checked before the code is used up, so the same code still works when the other one is finished.
        PendingRules.requireNonePending(transactions, userId, clock);

        try {
            otpClient.checkTransferCode(customerToken, reference, request.code());
        } catch (RequestRefusedException refused) {
            // Two presses at the same moment: the other one may have used the code just now.
            return alreadyConfirmed(reference, userId).orElseThrow(() -> refused);
        }
        return transactionService.moveMoney(transferRecorder.start(reference, userId), customerToken);
    }

    /** Empty = still waiting for the code. */
    private Optional<BankTransaction> alreadyConfirmed(String reference, Long userId) {
        TransferRequest transfer = requests.findByReferenceAndUserId(reference, userId)
                .orElseThrow(TransactionNotFoundException::new);
        if (transfer.getStatus() == TransferRequestStatus.CONFIRMED) {
            return transactions.findByReferenceAndUserId(reference, userId);
        }
        if (!Instant.now(clock).isBefore(transfer.getExpiresAt())) {
            throw new TransferExpiredException();
        }
        return Optional.empty();
    }
}