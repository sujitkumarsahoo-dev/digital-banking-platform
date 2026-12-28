package com.digitalbank.account.service;

import com.digitalbank.account.dto.KycCheckView;
import com.digitalbank.account.dto.OverrideCheckRequest;
import com.digitalbank.account.entity.CheckOutcome;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycAuditAction;
import com.digitalbank.account.entity.KycAuditLog;
import com.digitalbank.account.entity.KycCheckResult;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.exception.KycCheckNotFoundException;
import com.digitalbank.account.exception.WrongReviewStageException;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.KycAuditLogRepository;
import com.digitalbank.account.repository.KycCheckResultRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KycCheckServiceTest {

    private static final Long KYC_ID = 10L;
    private static final Long MAKER_ID = 4L;
    private static final String MAKER_NAME = "Meera Nair";
    private static final OverrideCheckRequest PASSED = new OverrideCheckRequest(true, " Form 60 seen ");

    @Mock KycApplicationRepository kycRepository;
    @Mock KycCheckResultRepository resultRepository;
    @Mock KycAuditLogRepository auditRepository;

    @InjectMocks KycCheckService checkService;

    private void kycIsIn(KycStatus status) {
        KycApplication kyc = new KycApplication();
        kyc.setId(KYC_ID);
        kyc.setStatus(status);
        when(kycRepository.findById(KYC_ID)).thenReturn(Optional.of(kyc));
    }

    @Test
    void override_keepsOriginalResult_andWritesAudit() {
        kycIsIn(KycStatus.MAKER_REVIEW);
        KycCheckResult result = new KycCheckResult();
        result.setCheckName("PAN_FORMAT");
        result.setOutcome(CheckOutcome.SKIPPED);
        when(resultRepository.findFirstByKycIdAndCheckNameOrderByIdDesc(KYC_ID, "PAN_FORMAT"))
                .thenReturn(Optional.of(result));

        KycCheckView view = checkService.override(KYC_ID, "PAN_FORMAT", MAKER_ID, MAKER_NAME, PASSED);

        assertThat(view.outcome()).isEqualTo(CheckOutcome.SKIPPED);
        assertThat(view.overriddenTo()).isEqualTo(CheckOutcome.PASS);

        ArgumentCaptor<KycAuditLog> audit = ArgumentCaptor.forClass(KycAuditLog.class);
        verify(auditRepository).save(audit.capture());
        assertThat(audit.getValue().getAction()).isEqualTo(KycAuditAction.CHECK_OVERRIDDEN);
        assertThat(audit.getValue().getActorName()).isEqualTo(MAKER_NAME);
        assertThat(audit.getValue().getComment()).isEqualTo("PAN_FORMAT: SKIPPED to PASS. Form 60 seen");
    }

    @Test
    void override_whenNotInMakerReview_isRefused() {
        kycIsIn(KycStatus.CHECKER_REVIEW);

        assertThatThrownBy(() -> checkService.override(KYC_ID, "PAN_FORMAT", MAKER_ID, MAKER_NAME, PASSED))
                .isInstanceOf(WrongReviewStageException.class);
        verifyNoInteractions(resultRepository, auditRepository);
    }

    @Test
    void override_forUnknownCheck_isRefused() {
        kycIsIn(KycStatus.MAKER_REVIEW);
        when(resultRepository.findFirstByKycIdAndCheckNameOrderByIdDesc(KYC_ID, "WRONG"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> checkService.override(KYC_ID, "WRONG", MAKER_ID, MAKER_NAME, PASSED))
                .isInstanceOf(KycCheckNotFoundException.class)
                .hasMessageContaining("WRONG");
        verifyNoInteractions(auditRepository);
    }
}