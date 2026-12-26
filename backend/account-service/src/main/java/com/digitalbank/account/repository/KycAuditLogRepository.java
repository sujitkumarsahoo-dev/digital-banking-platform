package com.digitalbank.account.repository;

import com.digitalbank.account.entity.KycAuditAction;
import com.digitalbank.account.entity.KycAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KycAuditLogRepository extends JpaRepository<KycAuditLog, Long> {

    List<KycAuditLog> findByKycIdOrderByIdAsc(Long kycId);

    Optional<KycAuditLog> findFirstByKycIdAndActionOrderByIdDesc(Long kycId, KycAuditAction action);
}