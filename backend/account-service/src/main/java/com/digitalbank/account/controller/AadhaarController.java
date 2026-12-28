package com.digitalbank.account.controller;

import com.digitalbank.account.dto.AadhaarOtpRequest;
import com.digitalbank.account.dto.AadhaarVerifyRequest;
import com.digitalbank.account.service.AadhaarOtpService;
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
@RequestMapping("/api/v1/kyc/aadhaar")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class AadhaarController {

    private final AadhaarOtpService aadhaarOtpService;

    @PostMapping("/otp")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void sendCode(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AadhaarOtpRequest request) {
        aadhaarOtpService.sendCode(Long.valueOf(jwt.getSubject()), request.aadhaarNumber());
    }

    @PostMapping("/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AadhaarVerifyRequest request) {
        aadhaarOtpService.verify(Long.valueOf(jwt.getSubject()), request.aadhaarNumber(), request.code());
    }
}