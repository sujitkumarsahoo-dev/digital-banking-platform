package com.digitalbank.account.workflow;

import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycAuditAction;
import com.digitalbank.account.entity.KycAuditLog;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.event.KycStatusChangedEvent;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.KycAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.delegate.JavaDelegate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Each method name must match the delegate name in kyc-review.bpmn. */
@Configuration
@RequiredArgsConstructor
public class KycStatusDelegates {

    private final KycApplicationRepository kycRepository;
    private final KycAuditLogRepository auditRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Bean
    public JavaDelegate kycInfoRequestDelegate() { return moveTo(KycStatus.INFO_REQUESTED); }

    @Bean
    public JavaDelegate kycApprovedDelegate() { return moveTo(KycStatus.APPROVED); }

    @Bean
    public JavaDelegate kycRejectedDelegate() { return moveTo(KycStatus.REJECTED); }

    @Bean
    public JavaDelegate kycExpiredDelegate() { return moveTo(KycStatus.EXPIRED); }

    /** Changes the status and announces it; KycEmailListener sends the email after the commit. */
    private JavaDelegate moveTo(KycStatus status) {
        return execution -> {
            KycApplication kyc = kycRepository.findById((Long) execution.getVariable("kycId")).orElseThrow();
            kyc.setStatus(status);
            kycRepository.save(kyc);
            eventPublisher.publishEvent(new KycStatusChangedEvent(kyc.getId(), kyc.getCustomerName(),
                    kyc.getCustomerEmail(), status, infoNeeded(kyc.getId(), status)));
        };
    }

    private String infoNeeded(Long kycId, KycStatus status) {
        if (status != KycStatus.INFO_REQUESTED) {
            return null;
        }
        return auditRepository.findFirstByKycIdAndActionOrderByIdDesc(kycId, KycAuditAction.INFO_REQUESTED)
                .map(KycAuditLog::getComment)
                .orElse(null);
    }
}