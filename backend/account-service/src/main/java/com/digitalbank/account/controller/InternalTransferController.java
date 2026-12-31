package com.digitalbank.account.controller;

import com.digitalbank.account.dto.TransferCheckRequest;
import com.digitalbank.account.dto.TransferCheckResult;
import com.digitalbank.account.service.CustomerTokenReader;
import com.digitalbank.account.service.TransferCheckService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** For our own services only. The gateway has no route to /internal. */
@RestController
@RequestMapping("/internal/accounts")
@PreAuthorize("hasAuthority('SCOPE_accounts.transfer')")
@RequiredArgsConstructor
public class InternalTransferController {

    private final TransferCheckService transferCheckService;
    private final CustomerTokenReader customerTokenReader;

    @PostMapping("/transfer-check")
    public TransferCheckResult check(@RequestHeader(name = "X-User-Token", required = false) String customerToken,
                                     @Valid @RequestBody TransferCheckRequest request) {
        return transferCheckService.check(customerTokenReader.customerId(customerToken), request);
    }
}