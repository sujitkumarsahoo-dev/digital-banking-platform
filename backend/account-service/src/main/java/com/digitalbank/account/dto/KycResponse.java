package com.digitalbank.account.dto;

import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;

import java.time.LocalDateTime;

/** What the customer sees. infoNeeded is filled only while the bank waits for a correction. */
public record KycResponse(Long id, KycStatus status, String maskedAadhaar, boolean panProvided,
                          LocalDateTime submittedAt, String infoNeeded) {

    public static KycResponse from(KycApplication kyc, String infoNeeded) {
        return new KycResponse(kyc.getId(), kyc.getStatus(), "XXXX-XXXX-" + kyc.getAadhaarLast4(),
                kyc.getPan() != null, kyc.getCreatedAt(), infoNeeded);
    }
}