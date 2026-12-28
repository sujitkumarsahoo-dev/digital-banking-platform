package com.digitalbank.account.dto;

import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;

import java.time.LocalDateTime;

/** What the customer sees. infoNeeded is filled only while the bank waits for a correction. */
public record KycResponse(Long kycId, String customerId, KycStatus status, String message, String maskedAadhaar,
                          boolean panProvided, LocalDateTime submittedAt, String infoNeeded) {

    public static KycResponse from(KycApplication kyc, String infoNeeded) {
        return new KycResponse(kyc.getId(), CustomerId.of(kyc.getUserId()), kyc.getStatus(),
                messageFor(kyc.getStatus()), "XXXX-XXXX-" + kyc.getAadhaarLast4(), kyc.getPan() != null,
                kyc.getCreatedAt(), infoNeeded);
    }

    /** Tells the customer what happens next, in plain words. */
    private static String messageFor(KycStatus status) {
        return switch (status) {
            case SUBMITTED, MAKER_REVIEW, CHECKER_REVIEW -> "Your KYC is being reviewed.";
            case INFO_REQUESTED -> "Please correct your details and submit them again.";
            case APPROVED -> "Your KYC is approved. You can now open an account.";
            case REJECTED -> "Your KYC was not approved. Please visit a branch with your original documents.";
            case EXPIRED -> "Your KYC request has expired. Please submit it again.";
        };
    }
}