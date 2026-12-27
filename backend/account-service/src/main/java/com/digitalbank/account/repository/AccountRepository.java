package com.digitalbank.account.repository;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    List<Account> findByUserIdOrderByCreatedAtAsc(Long userId);

    boolean existsByUserIdAndType(Long userId, AccountType type);

    Optional<Account> findByAccountNumberAndUserId(String accountNumber, Long userId);

    /** For admins only: customers must use the method above, which also checks the owner. */
    Optional<Account> findByAccountNumber(String accountNumber);

    @Query(value = "SELECT nextval('account_number_seq')", nativeQuery = true)
    long nextAccountSequence();
}