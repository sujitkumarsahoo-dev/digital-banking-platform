package com.digitalbank.account.controller;

import com.digitalbank.account.dto.CreateUnfreezeRequest;
import com.digitalbank.account.dto.UnfreezeDecisionRequest;
import com.digitalbank.account.dto.UnfreezeRequestView;
import com.digitalbank.account.service.UnfreezeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUnfreezeController {

    private final UnfreezeService unfreezeService;

    @PostMapping("/accounts/{accountNumber}/unfreeze-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public UnfreezeRequestView request(@AuthenticationPrincipal Jwt jwt,
                                       @PathVariable("accountNumber") String accountNumber,
                                       @Valid @RequestBody CreateUnfreezeRequest body) {
        return unfreezeService.request(accountNumber, Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("name"), body);
    }

    @GetMapping("/unfreeze-requests")
    public List<UnfreezeRequestView> pending() {
        return unfreezeService.pending();
    }

    @PostMapping("/unfreeze-requests/{id}/decision")
    public UnfreezeRequestView decide(@AuthenticationPrincipal Jwt jwt,
                                      @PathVariable("id") Long id,
                                      @Valid @RequestBody UnfreezeDecisionRequest body) {
        return unfreezeService.decide(id, Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("name"), body);
    }
}