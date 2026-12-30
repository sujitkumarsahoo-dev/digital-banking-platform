package com.digitalbank.transaction.controller;

import com.digitalbank.transaction.dto.StartTransferRequest;
import com.digitalbank.transaction.dto.StartTransferResponse;
import com.digitalbank.transaction.service.TransferStartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

    /** Moves no money. The customer confirms with the code in the next call. */
    @PostMapping("/initiate")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public StartTransferResponse initiate(@AuthenticationPrincipal Jwt jwt,
                                          @Valid @RequestBody StartTransferRequest request) {
        return transferStartService.start(Long.valueOf(jwt.getSubject()), jwt.getTokenValue(), request);
    }
}