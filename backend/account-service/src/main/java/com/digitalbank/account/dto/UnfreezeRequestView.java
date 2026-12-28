package com.digitalbank.account.dto;

import com.digitalbank.account.entity.UnfreezeRequest;
import com.digitalbank.account.entity.UnfreezeStatus;

import java.time.LocalDateTime;

public record UnfreezeRequestView(Long requestId, String accountNumber, UnfreezeStatus status, String reason,
                                  String requestedBy, LocalDateTime requestedAt,
                                  String decidedBy, String decisionNote, LocalDateTime decidedAt) {

    public static UnfreezeRequestView from(UnfreezeRequest request, String accountNumber) {
        return new UnfreezeRequestView(request.getId(), accountNumber, request.getStatus(), request.getReason(),
                request.getRequestedByName(), request.getRequestedAt(),
                request.getDecidedByName(), request.getDecisionNote(), request.getDecidedAt());
    }
}