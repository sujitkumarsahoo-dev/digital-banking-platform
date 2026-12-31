package com.digitalbank.transaction.repository;

import com.digitalbank.transaction.entity.TransferRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransferRequestRepository extends JpaRepository<TransferRequest, Long> {

    /** Always with the user id, so nobody can confirm someone else's transfer. */
    Optional<TransferRequest> findByReferenceAndUserId(String reference, Long userId);
}