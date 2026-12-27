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

    /** What the auto check decided. Never changed afterwards. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CheckOutcome outcome;

    /** What the maker decided instead; empty if there is no override. */
    @Enumerated(EnumType.STRING)
    @Column(name = "overridden_outcome", length = 10)
    private CheckOutcome overriddenOutcome;

    @Column(nullable = false, length = 200)
    private String detail;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}