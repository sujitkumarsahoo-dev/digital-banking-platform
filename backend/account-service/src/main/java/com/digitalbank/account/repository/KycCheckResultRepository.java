package com.digitalbank.account.repository;

import com.digitalbank.account.entity.KycCheckResult;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KycCheckResultRepository extends JpaRepository<KycCheckResult, Long> {
}