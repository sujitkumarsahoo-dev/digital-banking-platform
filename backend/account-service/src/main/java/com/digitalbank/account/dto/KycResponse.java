package com.digitalbank.account.dto;

import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;

import java.time.LocalDateTime;

public record KycResponse(Long id, KycStatus status, String maskedAadhaar, boolean panProvided,
                          LocalDateTime submittedAt) {

    public static KycResponse from(KycApplication kyc) {
        return new KycResponse(kyc.getId(), kyc.getStatus(), "XXXX-XXXX-" + kyc.getAadhaarLast4(),
                kyc.getPan() != null, kyc.getCreatedAt());
    }
}