package com.digitalbank.transaction.controller;

import com.digitalbank.transaction.dto.ConfirmTransferRequest;
import com.digitalbank.transaction.dto.StartTransferRequest;
import com.digitalbank.transaction.dto.StartTransferResponse;
import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.service.TransferConfirmService;
import com.digitalbank.transaction.service.TransferStartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transactions/transfer")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class TransferController {

    private final TransferStartService transferStartService;
    private final TransferConfirmService transferConfirmService;

    /** Moves no money. The customer confirms with the code in the next call. */
    @PostMapping("/initiate")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public StartTransferResponse initiate(@AuthenticationPrincipal Jwt jwt,
                                          @Valid @RequestBody StartTransferRequest request) {
        return transferStartService.start(userId(jwt), jwt.getTokenValue(), request);
    }

    /** Safe to call again: the reference makes sure the money moves only once. */
    @PostMapping("/confirm")
    public ResponseEntity<TransactionResponse> confirm(@AuthenticationPrincipal Jwt jwt,
                                                       @Valid @RequestBody ConfirmTransferRequest request) {
        return TransactionReply.of(transferConfirmService.confirm(userId(jwt), jwt.getTokenValue(), request));
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}