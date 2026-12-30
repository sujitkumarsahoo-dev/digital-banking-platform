package com.digitalbank.account.dto;

import com.digitalbank.account.entity.Beneficiary;

import java.time.Duration;
import java.time.Instant;

public record PayeeResponse(
        Long id,
        String nickname,
        String name,
        String accountNumber,
        Instant addedAt,
        Instant fullLimitFrom          // until then, only the small quick-transfer limit applies
) {
    public static PayeeResponse from(Beneficiary payee, Duration wait) {
        return new PayeeResponse(payee.getId(), payee.getNickname(), payee.getMaskedName(),
                payee.getAccountNumber(), payee.getCreatedAt(), payee.getCreatedAt().plus(wait));
    }
}