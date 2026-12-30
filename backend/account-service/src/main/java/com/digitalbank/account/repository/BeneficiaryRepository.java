package com.digitalbank.account.repository;

import com.digitalbank.account.entity.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {

    List<Beneficiary> findByUserIdOrderByNicknameAsc(Long userId);

    boolean existsByUserIdAndAccountNumber(Long userId, String accountNumber);

    Optional<Beneficiary> findByUserIdAndAccountNumber(Long userId, String accountNumber);

    /** Always with the user id, so nobody can touch someone else's payee. */
    Optional<Beneficiary> findByIdAndUserId(Long id, Long userId);
}