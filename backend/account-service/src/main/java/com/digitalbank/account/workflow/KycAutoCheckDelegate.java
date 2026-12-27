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
import java.util.Locale;
import java.util.Optional;

/** "KYC Auto Check" step. Records every result; a failed check never stops the flow. */
@Component
@RequiredArgsConstructor
public class KycAutoCheckDelegate implements JavaDelegate {

    private final KycApplicationRepository kycRepository;
    private final KycCheckResultRepository resultRepository;
    private final PanRegistry panRegistry;

    @Override
    public void execute(DelegateExecution execution) {
        Long kycId = (Long) execution.getVariable("kycId");
        KycApplication kyc = kycRepository.findById(kycId).orElseThrow();

        checkAge(kyc);
        checkPanFormat(kyc);
        checkPincode(kyc);
        Optional<String> panHolder = checkPanRegistry(kyc);
        checkNameMatch(kyc, panHolder);

        kyc.setStatus(KycStatus.MAKER_REVIEW);
    }

    // ---------- the five checks, in order ----------

    private void checkAge(KycApplication kyc) {
        int age = Period.between(kyc.getDateOfBirth(), LocalDate.now()).getYears();
        record(kyc, "AGE_18_PLUS", passIf(age >= 18), "Age " + age);
    }

    private void checkPanFormat(KycApplication kyc) {
        if (kyc.getPan() == null) {
            record(kyc, "PAN_FORMAT", CheckOutcome.SKIPPED, "PAN not provided");
        } else {
            record(kyc, "PAN_FORMAT", passIf(kyc.getPan().matches("[A-Z]{5}\\d{4}[A-Z]")), "Format ABCDE1234F");
        }
    }

    private void checkPincode(KycApplication kyc) {
        record(kyc, "PINCODE_FORMAT", passIf(kyc.getPincode().matches("[1-9]\\d{5}")), "6 digits");
    }

    /** Returns the PAN holder's name, so the next check can compare it. */
    private Optional<String> checkPanRegistry(KycApplication kyc) {
        if (kyc.getPan() == null) {
            record(kyc, "PAN_REGISTRY", CheckOutcome.SKIPPED, "PAN not provided");
            return Optional.empty();
        }
        Optional<String> holder = panRegistry.findHolderName(kyc.getPan());
        record(kyc, "PAN_REGISTRY", passIf(holder.isPresent()),
                holder.isPresent() ? "PAN exists" : "PAN not found in the registry");
        return holder;
    }

    private void checkNameMatch(KycApplication kyc, Optional<String> panHolder) {
        if (panHolder.isEmpty() || kyc.getCustomerName() == null) {
            record(kyc, "NAME_MATCH", CheckOutcome.SKIPPED, "No name to compare");
            return;
        }
        boolean same = normalize(panHolder.get()).equals(normalize(kyc.getCustomerName()));
        record(kyc, "NAME_MATCH", passIf(same),
                same ? "PAN name matches the profile" : "PAN name is different from the profile");
    }

    // ---------- helpers ----------

    /** Ignores capital letters and extra spaces. */
    private String normalize(String name) {
        return name.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    private CheckOutcome passIf(boolean ok) {
        return ok ? CheckOutcome.PASS : CheckOutcome.FAIL;
    }

    private void record(KycApplication kyc, String name, CheckOutcome outcome, String detail) {
        KycCheckResult result = new KycCheckResult();
        result.setKycId(kyc.getId());
        result.setCheckName(name);
        result.setOutcome(outcome);
        result.setDetail(detail);
        resultRepository.save(result);
    }
}