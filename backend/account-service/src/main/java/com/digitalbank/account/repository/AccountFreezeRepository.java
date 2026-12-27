package com.digitalbank.account.repository;

import com.digitalbank.account.entity.AccountFreeze;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountFreezeRepository extends JpaRepository<AccountFreeze, Long> {
}