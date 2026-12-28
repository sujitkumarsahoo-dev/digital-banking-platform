package com.digitalbank.account.controller;

import com.digitalbank.account.dto.CheckerDecisionRequest;
import com.digitalbank.account.dto.KycQueueItem;
import com.digitalbank.account.dto.KycReviewDetail;
import com.digitalbank.account.dto.MakerDecisionRequest;
import com.digitalbank.account.entity.ReviewStage;
import com.digitalbank.account.service.KycReviewService;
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

import java.util.List;

/** For bank staff only. Customers use KycController. */
@RestController
@RequestMapping("/api/v1/kyc/reviews")
@RequiredArgsConstructor
public class KycReviewController {

    private final KycReviewService reviewService;

    /** stage=MAKER needs role KYC_MAKER; stage=CHECKER needs role KYC_CHECKER. */
    @GetMapping
    @PreAuthorize("hasRole('KYC_' + #stage.name())")
    public List<KycQueueItem> queue(@RequestParam("stage") ReviewStage stage) {
        return reviewService.queue(stage);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('KYC_MAKER', 'KYC_CHECKER')")
    public KycReviewDetail detail(@PathVariable("id") Long id) {
        return reviewService.detail(id);
    }

    @PostMapping("/{id}/maker-decision")
    @PreAuthorize("hasRole('KYC_MAKER')")
    public KycReviewDetail makerDecision(@AuthenticationPrincipal Jwt jwt,
                                         @PathVariable("id") Long id,
                                         @Valid @RequestBody MakerDecisionRequest request) {
        return reviewService.makerDecision(id, Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("name"), request);
    }

    @PostMapping("/{id}/checker-decision")
    @PreAuthorize("hasRole('KYC_CHECKER')")
    public KycReviewDetail checkerDecision(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable("id") Long id,
                                           @Valid @RequestBody CheckerDecisionRequest request) {
        return reviewService.checkerDecision(id, Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("name"), request);
    }
}