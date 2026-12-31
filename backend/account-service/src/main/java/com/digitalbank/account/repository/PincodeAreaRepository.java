package com.digitalbank.account.repository;

import com.digitalbank.account.entity.PincodeArea;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PincodeAreaRepository extends JpaRepository<PincodeArea, String> {
}