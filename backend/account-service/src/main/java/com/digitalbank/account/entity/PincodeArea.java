package com.digitalbank.account.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "pincode_master")
@Getter
@Setter
public class PincodeArea {

    @Id
    @Column(length = 6)
    private String pincode;

    @Column(nullable = false, length = 60)
    private String city;

    @Column(nullable = false, length = 60)
    private String state;

    @Enumerated(EnumType.STRING)
    @Column(name = "area_type", nullable = false, length = 5)
    private AreaType areaType;
}