package com.digitalbank.account.workflow;

import com.digitalbank.account.entity.CheckOutcome;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycCheckResult;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.KycCheckResultRepository;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.Period;

/** "KYC Auto Check" step. Records every result; a failed check never stops the flow. */
@Component
@RequiredArgsConstructor
public class KycAutoCheckDelegate implements JavaDelegate {

    private final KycApplicationRepository kycRepository;
    private final KycCheckResultRepository resultRepository;

    @Override
    public void execute(DelegateExecution execution) {
        Long kycId = (Long) execution.getVariable("kycId");
        KycApplication kyc = kycRepository.findById(kycId).orElseThrow();

        int age = Period.between(kyc.getDateOfBirth(), LocalDate.now()).getYears();
        record(kycId, "AGE_18_PLUS", passIf(age >= 18), "Age " + age);

        if (kyc.getPan() == null) {
            record(kycId, "PAN_FORMAT", CheckOutcome.SKIPPED, "PAN not provided");
        } else {
            record(kycId, "PAN_FORMAT", passIf(kyc.getPan().matches("[A-Z]{5}\\d{4}[A-Z]")), "Format ABCDE1234F");
        }

        record(kycId, "PINCODE_FORMAT", passIf(kyc.getPincode().matches("[1-9]\\d{5}")), "6 digits");

        kyc.setStatus(KycStatus.MAKER_REVIEW);
    }

    private CheckOutcome passIf(boolean ok) {
        return ok ? CheckOutcome.PASS : CheckOutcome.FAIL;
    }

    private void record(Long kycId, String name, CheckOutcome outcome, String detail) {
        KycCheckResult result = new KycCheckResult();
        result.setKycId(kycId);
        result.setCheckName(name);
        result.setOutcome(outcome);
        result.setDetail(detail);
        resultRepository.save(result);
    }
}