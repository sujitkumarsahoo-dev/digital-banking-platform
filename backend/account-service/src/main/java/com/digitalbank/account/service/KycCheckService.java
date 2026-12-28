package com.digitalbank.account.service;

import com.digitalbank.account.dto.KycCheckView;
import com.digitalbank.account.dto.OverrideCheckRequest;
import com.digitalbank.account.entity.CheckOutcome;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycAuditAction;
import com.digitalbank.account.entity.KycAuditLog;
import com.digitalbank.account.entity.KycCheckResult;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.entity.ReviewStage;
import com.digitalbank.account.exception.KycCheckNotFoundException;
import com.digitalbank.account.exception.KycNotFoundException;
import com.digitalbank.account.exception.WrongReviewStageException;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.KycAuditLogRepository;
import com.digitalbank.account.repository.KycCheckResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class KycCheckService {

    private final KycApplicationRepository kycRepository;
    private final KycCheckResultRepository resultRepository;
    private final KycAuditLogRepository auditRepository;

    /** The maker replaces an auto check's result, with a reason. The original result stays. */
    @Transactional
    public KycCheckView override(Long kycId, String checkName, Long makerId, String makerName,
                                 OverrideCheckRequest request) {
        KycApplication kyc = kycRepository.findById(kycId)
                .orElseThrow(() -> new KycNotFoundException(kycId));
        if (kyc.getStatus() != KycStatus.MAKER_REVIEW) {
            throw new WrongReviewStageException(kycId, ReviewStage.MAKER);
        }
        KycCheckResult result = resultRepository.findFirstByKycIdAndCheckNameOrderByIdDesc(kycId, checkName)
                .orElseThrow(() -> new KycCheckNotFoundException(kycId, checkName));

        CheckOutcome newOutcome = request.passed() ? CheckOutcome.PASS : CheckOutcome.FAIL;
        result.setOverriddenOutcome(newOutcome);

        KycAuditLog log = new KycAuditLog();
        log.setKycId(kycId);
        log.setActorId(makerId);
        log.setActorName(makerName);
        log.setAction(KycAuditAction.CHECK_OVERRIDDEN);
        log.setComment(checkName + ": " + result.getOutcome() + " to " + newOutcome + ". "
                + request.reason().trim());
        auditRepository.save(log);

        return KycCheckView.from(result);
    }
}