package com.digitalbank.account.repository;

import com.digitalbank.account.entity.PanRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PanRecordRepository extends JpaRepository<PanRecord, String> {
}