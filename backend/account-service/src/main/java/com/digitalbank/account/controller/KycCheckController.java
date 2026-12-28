package com.digitalbank.account.controller;

import com.digitalbank.account.dto.KycCheckView;
import com.digitalbank.account.dto.OverrideCheckRequest;
import com.digitalbank.account.service.KycCheckService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/kyc/reviews/{kycId}/checks")
@RequiredArgsConstructor
public class KycCheckController {

    private final KycCheckService checkService;

    @PostMapping("/{checkName}/override")
    @PreAuthorize("hasRole('KYC_MAKER')")
    public KycCheckView override(@AuthenticationPrincipal Jwt jwt,
                                 @PathVariable("kycId") Long kycId,
                                 @PathVariable("checkName") String checkName,
                                 @Valid @RequestBody OverrideCheckRequest request) {
        return checkService.override(kycId, checkName, Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("name"), request);
    }
}