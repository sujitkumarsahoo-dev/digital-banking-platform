package com.digitalbank.transaction.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transactions")
@Getter
@Setter
public class BankTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 30)
    private String reference;

    /** The customer who asked for it. For a transfer, this is the sender. */
    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    /** Only for transfers. */
    @Column(name = "receiver_user_id", updatable = false)
    private Long receiverUserId;

    @Column(name = "idempotency_key", nullable = false, updatable = false, length = 64)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 12)
    private TransactionType type;

    @Column(name = "from_account", updatable = false, length = 12)
    private String fromAccount;

    @Column(name = "to_account", updatable = false, length = 12)
    private String toAccount;

    /** Only for transfers, partly hidden. */
    @Column(name = "sender_name", updatable = false, length = 160)
    private String senderName;

    /** Only for transfers, partly hidden. */
    @Column(name = "receiver_name", updatable = false, length = 160)
    private String receiverName;

    /** Only for transfers: true = counted in the small daily limit for new receivers. */
    @Column(name = "new_receiver", nullable = false, updatable = false)
    private boolean newReceiver;

    @Column(nullable = false, updatable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TransactionStatus status;

    @Column(name = "failure_reason")
    private String failureReason;

    @Column(name = "pan_required", nullable = false, updatable = false)
    private boolean panRequired;

    @Column(name = "from_balance_after", precision = 15, scale = 2)
    private BigDecimal fromBalanceAfter;

    @Column(name = "to_balance_after", precision = 15, scale = 2)
    private BigDecimal toBalanceAfter;

    /** From this moment on, account-service refuses to move the money. */
    @Column(nullable = false, updatable = false)
    private Instant deadline;

    /** From the customer's token. Used only when the result comes later, and never shown in an answer. */
    @Column(name = "customer_email", updatable = false)
    private String customerEmail;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}