package com.digitalbank.transaction.service;

import com.digitalbank.transaction.client.AccountClient;
import com.digitalbank.transaction.client.MovementAnswer;
import com.digitalbank.transaction.dto.NewTransaction;
import com.digitalbank.transaction.dto.StartedTransaction;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.exception.MoneyNotMovedException;
import com.digitalbank.transaction.exception.ResultUnknownException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Save as PENDING, move the money, save the result.
 * Not @Transactional on purpose: we must not hold a database connection while waiting for another service.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRecorder recorder;
    private final AccountClient accountClient;

    public BankTransaction run(NewTransaction request, String customerToken) {
        StartedTransaction started = recorder.start(request);
        BankTransaction transaction = started.transaction();

        // Only the first request may move money. A repeated one just gets the current state.
        if (started.repeated() || transaction.getStatus() == TransactionStatus.FAILED) {
            return transaction;
        }

        try {
            MovementAnswer answer = accountClient.move(transaction, customerToken);
            return recorder.succeed(transaction.getId(), answer.fromBalanceAfter(), answer.toBalanceAfter());
        } catch (MoneyNotMovedException ex) {
            return recorder.fail(transaction.getId(), ex.getMessage());
        } catch (ResultUnknownException ex) {
            log.warn("Transaction {} stays PENDING: {}", transaction.getReference(), ex.getMessage());
            return transaction;                  // never call it failed when we don't know
        }
    }
}