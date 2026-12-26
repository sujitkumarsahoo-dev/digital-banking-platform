package com.digitalbank.account.repository;

import com.digitalbank.account.entity.KycCheckResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KycCheckResultRepository extends JpaRepository<KycCheckResult, Long> {

    List<KycCheckResult> findByKycIdOrderByIdAsc(Long kycId);
}