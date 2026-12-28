package com.digitalbank.account.repository;

import com.digitalbank.account.entity.AadhaarVerification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AadhaarVerificationRepository extends JpaRepository<AadhaarVerification, Long> {
}