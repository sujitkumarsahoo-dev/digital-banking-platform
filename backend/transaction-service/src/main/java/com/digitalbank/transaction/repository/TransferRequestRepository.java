package com.digitalbank.transaction.repository;

import com.digitalbank.transaction.entity.TransferRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransferRequestRepository extends JpaRepository<TransferRequest, Long> {
}