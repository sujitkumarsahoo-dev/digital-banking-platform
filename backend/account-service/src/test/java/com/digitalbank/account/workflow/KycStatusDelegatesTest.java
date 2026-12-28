package com.digitalbank.account.workflow;

import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycAuditAction;
import com.digitalbank.account.entity.KycAuditLog;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.event.KycStatusChangedEvent;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.KycAuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.operaton.bpm.engine.delegate.DelegateExecution;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KycStatusDelegatesTest {

    @Mock KycApplicationRepository kycRepository;
    @Mock KycAuditLogRepository auditRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @Mock DelegateExecution execution;

    @InjectMocks KycStatusDelegates delegates;

    private final KycApplication kyc = new KycApplication();

    @BeforeEach
    void setUp() {
        kyc.setId(10L);
        kyc.setCustomerName("Neha Rao");
        kyc.setCustomerEmail("neha.rao@example.com");
        when(execution.getVariable("kycId")).thenReturn(10L);
        when(kycRepository.findById(10L)).thenReturn(Optional.of(kyc));
    }

    @Test
    void approved_changesStatus_andAnnouncesIt() throws Exception {
        delegates.kycApprovedDelegate().execute(execution);

        assertThat(kyc.getStatus()).isEqualTo(KycStatus.APPROVED);
        verify(eventPublisher).publishEvent(new KycStatusChangedEvent(
                10L, "Neha Rao", "neha.rao@example.com", KycStatus.APPROVED, null));
        verifyNoInteractions(auditRepository);
    }

    @Test
    void infoRequested_includesTheMakersComment() throws Exception {
        KycAuditLog log = new KycAuditLog();
        log.setComment("Please enter your own PAN.");
        when(auditRepository.findFirstByKycIdAndActionOrderByIdDesc(10L, KycAuditAction.INFO_REQUESTED))
                .thenReturn(Optional.of(log));

        delegates.kycInfoRequestDelegate().execute(execution);

        verify(eventPublisher).publishEvent(new KycStatusChangedEvent(
                10L, "Neha Rao", "neha.rao@example.com", KycStatus.INFO_REQUESTED, "Please enter your own PAN."));
    }
}