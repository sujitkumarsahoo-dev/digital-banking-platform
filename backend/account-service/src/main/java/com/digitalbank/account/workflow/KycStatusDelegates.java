package com.digitalbank.account.workflow;

import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.repository.KycApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Each method name must match the delegate name in kyc-review.bpmn. */
@Configuration
@RequiredArgsConstructor
public class KycStatusDelegates {

    private final KycApplicationRepository kycRepository;

    @Bean
    public JavaDelegate kycInfoRequestDelegate() { return moveTo(KycStatus.INFO_REQUESTED); }

    @Bean
    public JavaDelegate kycApprovedDelegate() { return moveTo(KycStatus.APPROVED); }

    @Bean
    public JavaDelegate kycRejectedDelegate() { return moveTo(KycStatus.REJECTED); }

    @Bean
    public JavaDelegate kycExpiredDelegate() { return moveTo(KycStatus.EXPIRED); }

    private JavaDelegate moveTo(KycStatus status) {
        return execution -> {
            var kyc = kycRepository.findById((Long) execution.getVariable("kycId")).orElseThrow();
            kyc.setStatus(status);
            kycRepository.save(kyc);
        };
    }
}