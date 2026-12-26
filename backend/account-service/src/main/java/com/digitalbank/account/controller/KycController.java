package com.digitalbank.account.controller;

import com.digitalbank.account.dto.KycResponse;
import com.digitalbank.account.dto.KycSubmitRequest;
import com.digitalbank.account.service.KycService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/kyc")
@RequiredArgsConstructor
public class KycController {

    private final KycService kycService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CUSTOMER')")
    public KycResponse submit(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody KycSubmitRequest request) {
        return kycService.submit(Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("name"), request);
    }

    @GetMapping("/me")
    public KycResponse myKyc(@AuthenticationPrincipal Jwt jwt) {
        return kycService.getMine(Long.valueOf(jwt.getSubject()));
    }
}