package com.digitalbank.account.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "aadhaar_verifications")
@Getter
@Setter
public class AadhaarVerification {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "aadhaar_hash", nullable = false, length = 100)
    private String aadhaarHash;

    @Column(name = "code_hash", nullable = false, length = 100)
    private String codeHash;

    /** Wrong codes entered so far. */
    @Column(nullable = false)
    private int attempts;

    @Column(name = "sent_at", nullable = false)
    private LocalDateTime sentAt;

    /** Empty until the right code is entered. */
    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;
}