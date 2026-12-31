package com.digitalbank.account.controller;

import com.digitalbank.account.dto.AddPayeeRequest;
import com.digitalbank.account.dto.PayeeCodeRequest;
import com.digitalbank.account.dto.PayeePreview;
import com.digitalbank.account.dto.PayeeResponse;
import com.digitalbank.account.service.BeneficiaryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/beneficiaries")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    @PostMapping("/otp")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PayeePreview sendCode(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PayeeCodeRequest request) {
        return beneficiaryService.sendCode(userId(jwt), jwt.getTokenValue(), request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PayeeResponse add(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AddPayeeRequest request) {
        return beneficiaryService.add(userId(jwt), jwt.getTokenValue(), request);
    }

    @GetMapping
    public List<PayeeResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return beneficiaryService.listMine(userId(jwt));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id) {
        beneficiaryService.delete(userId(jwt), id);
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}