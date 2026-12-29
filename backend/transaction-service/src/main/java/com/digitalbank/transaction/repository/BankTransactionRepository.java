package com.digitalbank.transaction.repository;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, Long> {

    Optional<BankTransaction> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    /**
     * Makes this customer's other requests wait until our database transaction ends.
     * There may be no row to lock yet, so PostgreSQL locks the customer's number instead.
     */
    @Query(value = "SELECT CAST(pg_advisory_xact_lock(:userId) AS text)", nativeQuery = true)
    String lockCustomer(@Param("userId") long userId);

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM BankTransaction t
            WHERE t.userId = :userId AND t.type = :type
              AND t.status IN :statuses AND t.createdAt >= :since
            """)
    BigDecimal totalSince(@Param("userId") Long userId,
                          @Param("type") TransactionType type,
                          @Param("statuses") Collection<TransactionStatus> statuses,
                          @Param("since") Instant since);
}