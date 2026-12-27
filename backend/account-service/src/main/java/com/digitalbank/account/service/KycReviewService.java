package com.digitalbank.account.service;

import com.digitalbank.account.dto.CheckerDecisionRequest;
import com.digitalbank.account.dto.KycQueueItem;
import com.digitalbank.account.dto.KycReviewDetail;
import com.digitalbank.account.dto.MakerDecisionRequest;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycAuditAction;
import com.digitalbank.account.entity.KycAuditLog;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.entity.ReviewStage;
import com.digitalbank.account.exception.CommentRequiredException;
import com.digitalbank.account.exception.KycNotFoundException;
import com.digitalbank.account.exception.SameReviewerException;
import com.digitalbank.account.exception.WrongReviewStageException;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.KycAuditLogRepository;
import com.digitalbank.account.repository.KycCheckResultRepository;
import lombok.RequiredArgsConstructor;
import org.operaton.bpm.engine.TaskService;
import org.operaton.bpm.engine.task.Task;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class KycReviewService {

    /** Ids of the "KYC Maker" and "KYC Checker" tasks in kyc-review.bpmn. */
    private static final String MAKER_TASK = "Activity_1r59qvm";
    private static final String CHECKER_TASK = "Activity_0i25su5";

    private final KycApplicationRepository kycRepository;
    private final KycCheckResultRepository resultRepository;
    private final KycAuditLogRepository auditRepository;
    private final TaskService taskService;

    @Transactional(readOnly = true)
    public List<KycQueueItem> queue(ReviewStage stage) {
        return kycRepository.findByStatusOrderByCreatedAtAsc(stage.status()).stream()
                .map(KycQueueItem::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public KycReviewDetail detail(Long kycId) {
        return toDetail(findKyc(kycId));
    }

    /** Status, audit row and workflow all change together, or not at all. */
    @Transactional
    public KycReviewDetail makerDecision(Long kycId, Long makerId, String makerName, MakerDecisionRequest request) {
        KycApplication kyc = findKyc(kycId);
        Task task = findTask(kyc, ReviewStage.MAKER, MAKER_TASK);

        switch (request.decision()) {
            case SEND_TO_CHECKER -> {
                audit(kycId, makerId, makerName, KycAuditAction.SENT_TO_CHECKER, request.comment());
                kyc.setStatus(KycStatus.CHECKER_REVIEW);
            }
            case REQUEST_INFO -> {
                requireComment(request.comment());
                audit(kycId, makerId, makerName, KycAuditAction.INFO_REQUESTED, request.comment());
                // kycInfoRequestDelegate sets INFO_REQUESTED when the workflow moves on
            }
        }

        taskService.setAssignee(task.getId(), makerId.toString());
        taskService.complete(task.getId(),
                Map.of("makerDecision", request.decision().name(), "makerId", makerId));

        return toDetail(kyc);
    }

    @Transactional
    public KycReviewDetail checkerDecision(Long kycId, Long checkerId, String checkerName,
                                           CheckerDecisionRequest request) {
        KycApplication kyc = findKyc(kycId);
        Task task = findTask(kyc, ReviewStage.CHECKER, CHECKER_TASK);

        // makerId was saved in the workflow by makerDecision
        if (checkerId.equals(taskService.getVariable(task.getId(), "makerId"))) {
            throw new SameReviewerException();
        }

        switch (request.decision()) {
            // kycApprovedDelegate sets APPROVED at the end of the workflow
            case APPROVE -> audit(kycId, checkerId, checkerName, KycAuditAction.APPROVED, request.comment());
            case REJECT -> {
                requireComment(request.comment());
                audit(kycId, checkerId, checkerName, KycAuditAction.REJECTED, request.comment());
                // kycRejectedDelegate sets REJECTED at the end of the workflow
            }
            case REFER_BACK -> {
                requireComment(request.comment());
                audit(kycId, checkerId, checkerName, KycAuditAction.REFERRED_BACK, request.comment());
                kyc.setStatus(KycStatus.MAKER_REVIEW);
            }
        }

        taskService.setAssignee(task.getId(), checkerId.toString());
        taskService.complete(task.getId(),
                Map.of("checkerDecision", request.decision().name(), "checkerId", checkerId));

        return toDetail(kyc);
    }

    // ---------- private helpers ----------

    private KycApplication findKyc(Long kycId) {
        return kycRepository.findById(kycId).orElseThrow(() -> new KycNotFoundException(kycId));
    }

    private Task findTask(KycApplication kyc, ReviewStage stage, String taskKey) {
        if (kyc.getStatus() != stage.status()) {
            throw new WrongReviewStageException(kyc.getId(), stage);
        }
        Task task = taskService.createTaskQuery()
                .processInstanceBusinessKey(kyc.getId().toString())
                .taskDefinitionKey(taskKey)
                .singleResult();
        if (task == null) {
            throw new WrongReviewStageException(kyc.getId(), stage);
        }
        return task;
    }

    private void requireComment(String comment) {
        if (isBlank(comment)) {
            throw new CommentRequiredException();
        }
    }

    private void audit(Long kycId, Long actorId, String actorName, KycAuditAction action, String comment) {
        KycAuditLog log = new KycAuditLog();
        log.setKycId(kycId);
        log.setActorId(actorId);
        log.setActorName(actorName);
        log.setAction(action);
        log.setComment(isBlank(comment) ? null : comment.trim());
        auditRepository.save(log);
    }

    private KycReviewDetail toDetail(KycApplication kyc) {
        return KycReviewDetail.from(kyc,
                resultRepository.findByKycIdOrderByIdAsc(kyc.getId()),
                auditRepository.findByKycIdOrderByIdAsc(kyc.getId()));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}