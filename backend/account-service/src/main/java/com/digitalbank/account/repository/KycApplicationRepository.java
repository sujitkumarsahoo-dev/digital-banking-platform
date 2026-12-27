package com.digitalbank.account.repository;

import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface KycApplicationRepository extends JpaRepository<KycApplication, Long> {

    boolean existsByUserIdAndStatusIn(Long userId, Collection<KycStatus> statuses);

    Optional<KycApplication> findFirstByUserIdOrderByCreatedAtDesc(Long userId);

    /** Oldest first, so nobody waits forever. */
    List<KycApplication> findByStatusOrderByCreatedAtAsc(KycStatus status);

    List<KycApplication> findByUserIdInAndStatus(Collection<Long> userIds, KycStatus status);
}