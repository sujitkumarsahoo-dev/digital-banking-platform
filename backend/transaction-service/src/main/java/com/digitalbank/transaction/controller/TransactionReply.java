package com.digitalbank.transaction.controller;

import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.entity.BankTransaction;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** The same answer for deposits, withdrawals and transfers. */
final class TransactionReply {

    private TransactionReply() {
    }

    static ResponseEntity<TransactionResponse> of(BankTransaction transaction) {
        HttpStatus status = switch (transaction.getStatus()) {
            case SUCCESS -> HttpStatus.OK;
            case PENDING -> HttpStatus.ACCEPTED;
            case FAILED -> HttpStatus.CONFLICT;
        };
        return ResponseEntity.status(status).body(TransactionResponse.from(transaction));
    }
}