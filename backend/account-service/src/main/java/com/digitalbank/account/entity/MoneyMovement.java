package com.digitalbank.account.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "money_movements")
@Getter
@Setter
public class MoneyMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true, updatable = false, length = 64)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 12)
    private MovementType type;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "from_account_id", updatable = false)
    private Long fromAccountId;

    @Column(name = "to_account_id", updatable = false)
    private Long toAccountId;

    @Column(nullable = false, updatable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "from_balance_after", updatable = false, precision = 15, scale = 2)
    private BigDecimal fromBalanceAfter;

    @Column(name = "to_balance_after", updatable = false, precision = 15, scale = 2)
    private BigDecimal toBalanceAfter;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}