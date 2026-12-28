package com.digitalbank.account.dto;

import com.digitalbank.account.entity.IncomeSource;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycAuditLog;
import com.digitalbank.account.entity.KycCheckResult;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.entity.MaritalStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything a reviewer sees: the customer's form, the auto check report and past decisions. */
public record KycReviewDetail(
        Long kycId, String customerId, String customerName, KycStatus status,
        LocalDate dateOfBirth, String fatherName, String motherName,
        String addressLine, String pincode, String city, String state,
        String maskedAadhaar, String pan,
        MaritalStatus maritalStatus, boolean pep, IncomeSource incomeSource,
        LocalDateTime submittedAt, List<KycCheckView> checks, List<KycAuditView> history) {

    /** Results must be ordered oldest first. */
    public static KycReviewDetail from(KycApplication kyc, List<KycCheckResult> results, List<KycAuditLog> logs) {
        return new KycReviewDetail(
                kyc.getId(), CustomerId.of(kyc.getUserId()), kyc.getCustomerName(), kyc.getStatus(),
                kyc.getDateOfBirth(), kyc.getFatherName(), kyc.getMotherName(),
                kyc.getAddressLine(), kyc.getPincode(), kyc.getCity(), kyc.getState(),
                "XXXX-XXXX-" + kyc.getAadhaarLast4(), kyc.getPan(),
                kyc.getMaritalStatus(), kyc.isPep(), kyc.getIncomeSource(),
                kyc.getCreatedAt(),
                latestOnly(results),
                logs.stream().map(KycAuditView::from).toList());
    }

    /** A newer result replaces the older one with the same check name. */
    private static List<KycCheckView> latestOnly(List<KycCheckResult> results) {
        Map<String, KycCheckResult> latest = new LinkedHashMap<>();
        results.forEach(result -> latest.put(result.getCheckName(), result));
        return latest.values().stream().map(KycCheckView::from).toList();
    }
}