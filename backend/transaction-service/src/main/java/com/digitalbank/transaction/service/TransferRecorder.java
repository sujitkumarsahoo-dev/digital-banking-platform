package com.digitalbank.transaction.service;

import com.digitalbank.transaction.dto.StartedTransaction;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.entity.TransferRequest;
import com.digitalbank.transaction.entity.TransferRequestStatus;
import com.digitalbank.transaction.exception.LimitExceededException;
import com.digitalbank.transaction.exception.TransactionNotFoundException;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import com.digitalbank.transaction.repository.TransferRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/** Turns a confirmed request into a transaction, exactly once. */
@Service
@RequiredArgsConstructor
public class TransferRecorder {

    private final TransferRequestRepository requests;
    private final BankTransactionRepository transactions;
    private final TransferLimits limits;
    private final Clock clock;

    /** Saves the transfer as PENDING, or as FAILED if a limit was used up in the meantime. No money has moved yet. */
    @Transactional
    public StartedTransaction start(String reference, Long userId) {
        // Lock first, then read: a second "Confirm" waits here, and then sees that the first one is done.
        transactions.lockCustomer(userId);
        TransferRequest request = requests.findByReferenceAndUserId(reference, userId)
                .orElseThrow(TransactionNotFoundException::new);
        if (request.getStatus() == TransferRequestStatus.CONFIRMED) {
            return new StartedTransaction(transactions.findByReferenceAndUserId(reference, userId)
                    .orElseThrow(TransactionNotFoundException::new), true);
        }

        String problem = limitProblem(request);
        BankTransaction transaction = create(request);
        transaction.setStatus(problem == null ? TransactionStatus.PENDING : TransactionStatus.FAILED);
        transaction.setFailureReason(problem);
        request.setStatus(TransferRequestStatus.CONFIRMED);
        return new StartedTransaction(transactions.save(transaction), false);
    }

    // ---------- private helpers ----------

    /** The limits were fine when the transfer was started, but another one may have used them up. */
    private String limitProblem(TransferRequest request) {
        try {
            limits.check(request.getUserId(), request.getAmount(), request.isTrusted());
            return null;
        } catch (LimitExceededException ex) {
            return ex.getMessage();
        }
    }

    private BankTransaction create(TransferRequest request) {
        Instant now = Instant.now(clock);
        BankTransaction transaction = new BankTransaction();
        transaction.setReference(request.getReference());
        transaction.setIdempotencyKey(request.getReference());   // one request can become only one transaction
        transaction.setUserId(request.getUserId());
        transaction.setReceiverUserId(request.getReceiverUserId());
        transaction.setType(TransactionType.TRANSFER);
        transaction.setFromAccount(request.getFromAccount());
        transaction.setToAccount(request.getToAccount());
        transaction.setSenderName(request.getSenderName());
        transaction.setReceiverName(request.getReceiverName());
        transaction.setNewReceiver(!request.isTrusted());
        transaction.setAmount(request.getAmount());
        transaction.setCustomerEmail(LoggedInCustomer.email());
        transaction.setDeadline(PendingRules.deadline(now));
        transaction.setCreatedAt(now);
        transaction.setUpdatedAt(now);
        return transaction;
    }
}