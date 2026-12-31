package com.digitalbank.auth.repository;

import com.digitalbank.auth.entity.ServiceClient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ServiceClientRepository extends JpaRepository<ServiceClient, Long> {

    Optional<ServiceClient> findByClientIdAndEnabledTrue(String clientId);
}