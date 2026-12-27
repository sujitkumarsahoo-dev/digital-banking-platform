package com.digitalbank.account.repository;

import com.digitalbank.account.entity.AccountFreeze;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AccountFreezeRepository extends JpaRepository<AccountFreeze, Long> {

    /** The freeze that is active now, if any. */
    Optional<AccountFreeze> findFirstByAccountIdAndUnfrozenAtIsNull(Long accountId);
}