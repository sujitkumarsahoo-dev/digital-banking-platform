package com.digitalbank.transaction.controller;

import com.digitalbank.transaction.dto.DepositRequest;
import com.digitalbank.transaction.dto.NewTransaction;
import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.exception.InvalidIdempotencyKeyException;
import com.digitalbank.transaction.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transactions")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class TransactionController {

    private static final int MAX_KEY_LENGTH = 64;

    private final TransactionService transactionService;

    @PostMapping("/deposit")
    public ResponseEntity<TransactionResponse> deposit(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(name = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody DepositRequest request) {
        NewTransaction deposit = NewTransaction.deposit(
                Long.valueOf(jwt.getSubject()), checked(key), request.accountNumber(), request.amount());

        BankTransaction result = transactionService.run(deposit, jwt.getTokenValue());
        return ResponseEntity.status(httpStatus(result)).body(TransactionResponse.fromDeposit(result));
    }

    // ---------- private helpers ----------

    private String checked(String key) {
        if (key == null || key.isBlank() || key.length() > MAX_KEY_LENGTH) {
            throw new InvalidIdempotencyKeyException();
        }
        return key;
    }

    private HttpStatus httpStatus(BankTransaction transaction) {
        return switch (transaction.getStatus()) {
            case SUCCESS -> HttpStatus.OK;
            case PENDING -> HttpStatus.ACCEPTED;
            case FAILED -> HttpStatus.CONFLICT;
        };
    }
}