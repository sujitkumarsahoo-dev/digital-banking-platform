package com.digitalbank.account.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "pan_registry")
@Getter
@Setter
public class PanRecord {

    @Id
    @Column(length = 10)
    private String pan;

    @Column(name = "holder_name", nullable = false, length = 160)
    private String holderName;
}