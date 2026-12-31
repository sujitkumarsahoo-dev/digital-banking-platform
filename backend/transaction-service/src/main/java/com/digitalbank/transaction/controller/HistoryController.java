package com.digitalbank.transaction.controller;

import com.digitalbank.transaction.dto.HistoryFilter;
import com.digitalbank.transaction.dto.HistoryItem;
import com.digitalbank.transaction.dto.PageResponse;
import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.service.HistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Reading only. Everything that moves money is in TransactionController. */
@RestController
@RequestMapping("/api/v1/transactions")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class HistoryController {

    private final HistoryService historyService;

    /** Dates look like 2026-12-29. Both dates are included. */
    @GetMapping
    public PageResponse<HistoryItem> history(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(name = "accountNumber", required = false) String accountNumber,
            @RequestParam(name = "type", required = false) TransactionType type,
            @RequestParam(name = "from", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "page", defaultValue = "0") int page) {
        return historyService.search(userId(jwt), new HistoryFilter(accountNumber, type, from, to), page);
    }

    @GetMapping("/{reference}")
    public TransactionResponse one(@AuthenticationPrincipal Jwt jwt,
                                   @PathVariable("reference") String reference) {
        return historyService.getMine(userId(jwt), reference);
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}