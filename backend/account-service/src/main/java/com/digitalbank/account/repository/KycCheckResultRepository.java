package com.digitalbank.account.repository;

import com.digitalbank.account.entity.KycCheckResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KycCheckResultRepository extends JpaRepository<KycCheckResult, Long> {

    List<KycCheckResult> findByKycIdOrderByIdAsc(Long kycId);

    /** The latest result, because checks run again after a resubmission. */
    Optional<KycCheckResult> findFirstByKycIdAndCheckNameOrderByIdDesc(Long kycId, String checkName);
}