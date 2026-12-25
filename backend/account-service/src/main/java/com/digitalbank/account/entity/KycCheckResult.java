package com.digitalbank.account.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "kyc_check_results")
@Getter
@Setter
public class KycCheckResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kyc_id", nullable = false)
    private Long kycId;

    @Column(name = "check_name", nullable = false, length = 30)
    private String checkName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CheckOutcome outcome;

    @Column(nullable = false, length = 200)
    private String detail;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}