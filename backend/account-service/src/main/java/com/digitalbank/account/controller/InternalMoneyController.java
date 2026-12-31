package com.digitalbank.account.controller;

import com.digitalbank.account.dto.MovementLookup;
import com.digitalbank.account.dto.MovementOutcome;
import com.digitalbank.account.dto.MovementRequest;
import com.digitalbank.account.dto.MovementResult;
import com.digitalbank.account.service.CustomerTokenReader;
import com.digitalbank.account.service.MoneyService;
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
public class InternalMoneyController {

    private final MoneyService moneyService;
    private final CustomerTokenReader customerTokenReader;

    /** Safe to call again with the same key: the money moves only the first time. */
    @PostMapping("/movements")
    public MovementResult move(@RequestHeader(name = "X-User-Token", required = false) String customerToken,
                               @Valid @RequestBody MovementRequest request) {
        Long customerId = customerTokenReader.customerId(customerToken);
        return moneyService.move(request.toCommand(customerId));
    }

    /** For the repair job. There is no customer token, because the customer may have logged out long ago. */
    @PostMapping("/movements/outcome")
    public MovementOutcome outcome(@Valid @RequestBody MovementLookup lookup) {
        return moneyService.outcome(lookup);
    }
}