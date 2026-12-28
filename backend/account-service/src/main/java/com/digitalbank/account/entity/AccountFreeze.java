package com.digitalbank.account.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "account_freezes")
@Getter
@Setter
public class AccountFreeze {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false, updatable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 30)
    private FreezeReason reason;

    @Column(updatable = false, length = 500)
    private String note;

    @Column(name = "frozen_by", nullable = false, updatable = false)
    private Long frozenBy;

    @Column(name = "frozen_by_name", nullable = false, updatable = false, length = 160)
    private String frozenByName;

    @CreationTimestamp
    @Column(name = "frozen_at", nullable = false, updatable = false)
    private LocalDateTime frozenAt;

    /** Empty while the account is frozen. */
    @Column(name = "unfrozen_at")
    private LocalDateTime unfrozenAt;
}