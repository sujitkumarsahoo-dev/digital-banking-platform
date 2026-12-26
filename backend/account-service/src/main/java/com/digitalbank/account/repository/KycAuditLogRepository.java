package com.digitalbank.account.repository;

import com.digitalbank.account.entity.KycAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KycAuditLogRepository extends JpaRepository<KycAuditLog, Long> {

    List<KycAuditLog> findByKycIdOrderByIdAsc(Long kycId);
}