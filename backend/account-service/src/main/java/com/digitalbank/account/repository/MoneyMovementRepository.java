package com.digitalbank.account.repository;

import com.digitalbank.account.entity.MoneyMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MoneyMovementRepository extends JpaRepository<MoneyMovement, Long> {

    Optional<MoneyMovement> findByIdempotencyKey(String idempotencyKey);
}