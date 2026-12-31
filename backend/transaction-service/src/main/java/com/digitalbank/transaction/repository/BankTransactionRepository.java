package com.digitalbank.transaction.repository;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, Long> {

    Optional<BankTransaction> findByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    /** Always with the user id, so nobody can read someone else's transaction. */
    Optional<BankTransaction> findByReferenceAndUserId(String reference, Long userId);

    /** A transfer this customer received. They never see a failed or unfinished one. */
    @Query("""
            SELECT t FROM BankTransaction t
            WHERE t.reference = :reference AND t.receiverUserId = :userId
              AND t.status = com.digitalbank.transaction.entity.TransactionStatus.SUCCESS
            """)
    Optional<BankTransaction> findReceived(@Param("reference") String reference, @Param("userId") Long userId);

    /** The customer's open transaction, if there is one. */
    Optional<BankTransaction> findFirstByUserIdAndStatusOrderByDeadlineDesc(Long userId, TransactionStatus status);

    /** The oldest open ones, for the repair job. */
    List<BankTransaction> findTop50ByStatusAndCreatedAtBeforeOrderByCreatedAt(TransactionStatus status, Instant before);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM BankTransaction t WHERE t.id = :id")
    Optional<BankTransaction> findForUpdate(@Param("id") Long id);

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

    /** Only transfers to typed account numbers and to payees that were saved very recently. */
    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM BankTransaction t
            WHERE t.userId = :userId AND t.newReceiver = true
              AND t.status IN :statuses AND t.createdAt >= :since
            """)
    BigDecimal totalToNewReceivers(@Param("userId") Long userId,
                                   @Param("statuses") Collection<TransactionStatus> statuses,
                                   @Param("since") Instant since);

    /** What the customer did, and what they received. An empty accountNumber means all accounts. */
    @Query("""
            SELECT t FROM BankTransaction t
            WHERE (t.userId = :userId
                   OR (t.receiverUserId = :userId
                       AND t.status = com.digitalbank.transaction.entity.TransactionStatus.SUCCESS))
              AND t.type IN :types
              AND (:accountNumber = '' OR t.fromAccount = :accountNumber OR t.toAccount = :accountNumber)
              AND t.createdAt >= :from AND t.createdAt < :until
            """)
    Page<BankTransaction> search(@Param("userId") Long userId,
                                 @Param("accountNumber") String accountNumber,
                                 @Param("types") Collection<TransactionType> types,
                                 @Param("from") Instant from,
                                 @Param("until") Instant until,
                                 Pageable pageable);
}