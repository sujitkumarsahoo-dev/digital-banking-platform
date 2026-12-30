package com.digitalbank.account.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "beneficiaries")
@Getter
@Setter
public class Beneficiary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "account_number", nullable = false, updatable = false, length = 12)
    private String accountNumber;

    @Column(nullable = false, length = 50)
    private String nickname;

    @Column(name = "masked_name", nullable = false, length = 160)
    private String maskedName;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}