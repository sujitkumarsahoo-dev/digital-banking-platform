package com.digitalbank.account.controller;

import com.digitalbank.account.dto.AdminAccountResponse;
import com.digitalbank.account.dto.FreezeRequest;
import com.digitalbank.account.dto.PageResponse;
import com.digitalbank.account.service.AdminAccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Admins only: the rule on the class covers every method. */
@RestController
@RequestMapping("/api/v1/admin/accounts")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminAccountController {

    private final AdminAccountService adminAccountService;

    @GetMapping
    public PageResponse<AdminAccountResponse> list(@RequestParam(name = "page", defaultValue = "0") int page,
                                                   @RequestParam(name = "size", defaultValue = "20") int size) {
        return adminAccountService.list(page, size);
    }

    @PostMapping("/{accountNumber}/freeze")
    public AdminAccountResponse freeze(@AuthenticationPrincipal Jwt jwt,
                                       @PathVariable("accountNumber") String accountNumber,
                                       @Valid @RequestBody FreezeRequest request) {
        return adminAccountService.freeze(accountNumber, Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("name"), request);
    }
}