package com.digitalbank.account.dto;

import com.digitalbank.account.entity.IncomeSource;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycAuditLog;
import com.digitalbank.account.entity.KycCheckResult;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.entity.MaritalStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Everything a reviewer sees: the customer's form, the auto check report and past decisions. */
public record KycReviewDetail(
        Long id, Long userId, String customerName, KycStatus status,
        LocalDate dateOfBirth, String fatherName, String motherName,
        String addressLine, String pincode, String city, String state,
        String maskedAadhaar, String pan,
        MaritalStatus maritalStatus, boolean pep, IncomeSource incomeSource,
        LocalDateTime submittedAt, List<KycCheckView> checks, List<KycAuditView> history) {

    public static KycReviewDetail from(KycApplication kyc, List<KycCheckResult> results, List<KycAuditLog> logs) {
        return new KycReviewDetail(
                kyc.getId(), kyc.getUserId(), kyc.getCustomerName(), kyc.getStatus(),
                kyc.getDateOfBirth(), kyc.getFatherName(), kyc.getMotherName(),
                kyc.getAddressLine(), kyc.getPincode(), kyc.getCity(), kyc.getState(),
                "XXXX-XXXX-" + kyc.getAadhaarLast4(), kyc.getPan(),
                kyc.getMaritalStatus(), kyc.isPep(), kyc.getIncomeSource(),
                kyc.getCreatedAt(),
                results.stream().map(KycCheckView::from).toList(),
                logs.stream().map(KycAuditView::from).toList());
    }
}