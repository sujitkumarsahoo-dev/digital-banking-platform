package com.digitalbank.account.dto;

import com.digitalbank.account.entity.KycAuditAction;
import com.digitalbank.account.entity.KycAuditLog;

import java.time.LocalDateTime;

public record KycAuditView(KycAuditAction action, String by, String comment, LocalDateTime at) {

    public static KycAuditView from(KycAuditLog log) {
        return new KycAuditView(log.getAction(), log.getActorName(), log.getComment(), log.getCreatedAt());
    }
}