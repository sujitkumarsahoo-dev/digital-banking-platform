package com.digitalbank.account.repository;

import com.digitalbank.account.entity.UnfreezeRequest;
import com.digitalbank.account.entity.UnfreezeStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UnfreezeRequestRepository extends JpaRepository<UnfreezeRequest, Long> {

    boolean existsByAccountIdAndStatus(Long accountId, UnfreezeStatus status);

    List<UnfreezeRequest> findByStatusOrderByIdAsc(UnfreezeStatus status);
}