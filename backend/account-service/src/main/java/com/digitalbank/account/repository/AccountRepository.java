package com.digitalbank.account.repository;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    List<Account> findByUserIdOrderByCreatedAtAsc(Long userId);

    boolean existsByUserIdAndType(Long userId, AccountType type);

    Optional<Account> findByAccountNumberAndUserId(String accountNumber, Long userId);

    /** For admins only: customers must use the method above, which also checks the owner. */
    Optional<Account> findByAccountNumber(String accountNumber);

    /**
     * Locks the rows until the transaction ends, so nobody else can change these balances.
     * Always locks in id order: two opposite transfers can then never wait for each other forever (deadlock).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.accountNumber IN :accountNumbers ORDER BY a.id")
    List<Account> findAllForUpdate(@Param("accountNumbers") Collection<String> accountNumbers);

    @Query(value = "SELECT nextval('account_number_seq')", nativeQuery = true)
    long nextAccountSequence();
}