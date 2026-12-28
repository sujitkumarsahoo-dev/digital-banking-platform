package com.digitalbank.account.service;

import com.digitalbank.account.dto.Customer;
import com.digitalbank.account.dto.KycResponse;
import com.digitalbank.account.dto.KycSubmitRequest;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycAuditAction;
import com.digitalbank.account.entity.KycAuditLog;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.exception.KycAlreadyExistsException;
import com.digitalbank.account.exception.KycNotAwaitingCustomerException;
import com.digitalbank.account.exception.KycNotFoundException;
import com.digitalbank.account.exception.UnderageException;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.KycAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.RuntimeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class KycService {

    /** Both must match kyc-review.bpmn. */
    private static final String PROCESS_KEY = "kyc-review";
    private static final String RESUBMITTED_MESSAGE = "KycResubmitted";

    /** Every status except EXPIRED blocks a new application (rejected customers visit a branch). */
    private static final Set<KycStatus> BLOCKING = EnumSet.complementOf(EnumSet.of(KycStatus.EXPIRED));

    private final KycApplicationRepository kycRepository;
    private final KycAuditLogRepository auditRepository;
    private final AadhaarOtpService aadhaarOtpService;
    private final RuntimeService runtimeService;

    @Transactional
    public KycResponse submit(Customer customer, KycSubmitRequest request) {
        requireAdult(request.dateOfBirth());
        if (kycRepository.existsByUserIdAndStatusIn(customer.userId(), BLOCKING)) {
            throw new KycAlreadyExistsException();
        }
        aadhaarOtpService.useVerified(customer.userId(), request.aadhaarNumber());

        KycApplication kyc = new KycApplication();
        kyc.setUserId(customer.userId());
        fillForm(kyc, customer, request);
        KycApplication saved = kycRepository.save(kyc);

        // Runs the auto checks right away, then waits at the maker's task
        runtimeService.startProcessInstanceByKey(PROCESS_KEY, saved.getId().toString(),
                Map.of("kycId", saved.getId()));

        return KycResponse.from(saved, null);
    }

    /** The customer corrects the form after the maker asked for information. */
    @Transactional
    public KycResponse resubmit(Customer customer, KycSubmitRequest request) {
        KycApplication kyc = findLatest(customer.userId());
        if (kyc.getStatus() != KycStatus.INFO_REQUESTED) {
            throw new KycNotAwaitingCustomerException();
        }
        requireAdult(request.dateOfBirth());
        aadhaarOtpService.useVerified(customer.userId(), request.aadhaarNumber());

        fillForm(kyc, customer, request);
        auditResubmission(kyc.getId(), customer);

        // Wakes the waiting workflow: the auto checks run again, then the maker's task
        runtimeService.createMessageCorrelation(RESUBMITTED_MESSAGE)
                .processInstanceBusinessKey(kyc.getId().toString())
                .correlate();

        return KycResponse.from(kyc, null);
    }

    @Transactional(readOnly = true)
    public KycResponse getMine(Long userId) {
        KycApplication kyc = findLatest(userId);
        return KycResponse.from(kyc, infoNeeded(kyc));
    }

    // ---------- private helpers ----------

    private KycApplication findLatest(Long userId) {
        return kycRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                .orElseThrow(KycNotFoundException::new);
    }

    private void requireAdult(LocalDate dateOfBirth) {
        if (Period.between(dateOfBirth, LocalDate.now()).getYears() < 18) {
            throw new UnderageException();
        }
    }

    private void fillForm(KycApplication kyc, Customer customer, KycSubmitRequest request) {
        kyc.setCustomerName(customer.name());
        kyc.setCustomerEmail(customer.email());
        kyc.setDateOfBirth(request.dateOfBirth());
        kyc.setFatherName(request.fatherName().trim());
        kyc.setMotherName(request.motherName().trim());
        kyc.setAddressLine(request.addressLine().trim());
        kyc.setPincode(request.pincode());
        kyc.setCity(request.city().trim());
        kyc.setState(request.state().trim());
        kyc.setAadhaarLast4(request.aadhaarNumber().substring(8));   // keep only the last 4 digits
        kyc.setPan(isBlank(request.pan()) ? null : request.pan().toUpperCase());
        kyc.setMaritalStatus(request.maritalStatus());
        kyc.setPep(request.pep());
        kyc.setIncomeSource(request.incomeSource());
        kyc.setStatus(KycStatus.SUBMITTED);
    }

    private void auditResubmission(Long kycId, Customer customer) {
        KycAuditLog log = new KycAuditLog();
        log.setKycId(kycId);
        log.setActorId(customer.userId());
        log.setActorName(customer.name());
        log.setAction(KycAuditAction.RESUBMITTED);
        auditRepository.save(log);
    }

    /** The maker's latest comment, shown only while we wait for the customer. */
    private String infoNeeded(KycApplication kyc) {
        if (kyc.getStatus() != KycStatus.INFO_REQUESTED) {
            return null;
        }
        return auditRepository.findFirstByKycIdAndActionOrderByIdDesc(kyc.getId(), KycAuditAction.INFO_REQUESTED)
                .map(KycAuditLog::getComment)
                .orElse(null);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}