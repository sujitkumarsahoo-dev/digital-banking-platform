package com.digitalbank.account.service;

import com.digitalbank.account.dto.KycResponse;
import com.digitalbank.account.dto.KycSubmitRequest;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.exception.KycAlreadyExistsException;
import com.digitalbank.account.exception.KycNotFoundException;
import com.digitalbank.account.exception.UnderageException;
import com.digitalbank.account.repository.KycApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.EnumSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class KycService {

    /** Every status except EXPIRED blocks a new application (rejected customers visit a branch). */
    private static final Set<KycStatus> BLOCKING = EnumSet.complementOf(EnumSet.of(KycStatus.EXPIRED));

    private final KycApplicationRepository kycRepository;

    @Transactional
    public KycResponse submit(Long userId, KycSubmitRequest request) {
        if (Period.between(request.dateOfBirth(), LocalDate.now()).getYears() < 18) {
            throw new UnderageException();
        }
        if (kycRepository.existsByUserIdAndStatusIn(userId, BLOCKING)) {
            throw new KycAlreadyExistsException();
        }

        KycApplication kyc = new KycApplication();
        kyc.setUserId(userId);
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

        return KycResponse.from(kycRepository.save(kyc));
    }

    @Transactional(readOnly = true)
    public KycResponse getMine(Long userId) {
        return kycRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                .map(KycResponse::from)
                .orElseThrow(KycNotFoundException::new);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}