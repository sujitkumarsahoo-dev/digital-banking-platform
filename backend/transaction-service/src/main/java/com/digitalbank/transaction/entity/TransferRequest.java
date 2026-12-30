package com.digitalbank.transaction.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "transfer_requests")
@Getter
@Setter
public class TransferRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 30)
    private String reference;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "receiver_user_id", updatable = false)
    private Long receiverUserId;

    @Column(name = "from_account", nullable = false, updatable = false, length = 12)
    private String fromAccount;

    @Column(name = "to_account", nullable = false, updatable = false, length = 12)
    private String toAccount;

    @Column(name = "sender_name", updatable = false, length = 160)
    private String senderName;

    @Column(name = "receiver_name", nullable = false, updatable = false, length = 160)
    private String receiverName;

    @Column(nullable = false, updatable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, updatable = false)
    private boolean trusted;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TransferRequestStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false, updatable = false)
    private Instant expiresAt;
}