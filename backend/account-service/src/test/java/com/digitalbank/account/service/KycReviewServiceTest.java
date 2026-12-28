package com.digitalbank.account.service;

import com.digitalbank.account.dto.CheckerDecisionRequest;
import com.digitalbank.account.dto.KycQueueItem;
import com.digitalbank.account.dto.KycReviewDetail;
import com.digitalbank.account.dto.MakerDecisionRequest;
import com.digitalbank.account.entity.CheckOutcome;
import com.digitalbank.account.entity.CheckerDecision;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycAuditAction;
import com.digitalbank.account.entity.KycAuditLog;
import com.digitalbank.account.entity.KycCheckResult;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.entity.MakerDecision;
import com.digitalbank.account.entity.ReviewStage;
import com.digitalbank.account.exception.CommentRequiredException;
import com.digitalbank.account.exception.KycNotFoundException;
import com.digitalbank.account.exception.SameReviewerException;
import com.digitalbank.account.exception.WrongReviewStageException;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.KycAuditLogRepository;
import com.digitalbank.account.repository.KycCheckResultRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.operaton.bpm.engine.TaskService;
import org.operaton.bpm.engine.task.Task;
import org.operaton.bpm.engine.task.TaskQuery;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KycReviewServiceTest {

    private static final Long KYC_ID = 10L;
    private static final Long MAKER_ID = 4L;
    private static final String MAKER_NAME = "Meera Nair";
    private static final Long CHECKER_ID = 5L;
    private static final String CHECKER_NAME = "Arjun Menon";

    @Mock KycApplicationRepository kycRepository;
    @Mock KycCheckResultRepository resultRepository;
    @Mock KycAuditLogRepository auditRepository;
    @Mock TaskService taskService;
    @Mock Task task;
    @Mock(answer = Answers.RETURNS_SELF) TaskQuery taskQuery;

    @InjectMocks KycReviewService reviewService;

    private KycApplication kyc(KycStatus status) {
        KycApplication kyc = new KycApplication();
        kyc.setId(KYC_ID);
        kyc.setUserId(3L);
        kyc.setAadhaarLast4("0123");
        kyc.setStatus(status);
        return kyc;
    }

    private KycApplication waitingWithTask(KycStatus status) {
        KycApplication kyc = kyc(status);
        when(kycRepository.findById(KYC_ID)).thenReturn(Optional.of(kyc));
        when(taskService.createTaskQuery()).thenReturn(taskQuery);
        doReturn(task).when(taskQuery).singleResult();
        return kyc;
    }

    private KycApplication waitingForMaker() {
        return waitingWithTask(KycStatus.MAKER_REVIEW);
    }

    /** Meera (MAKER_ID) has already sent it to the checker. */
    private KycApplication waitingForChecker() {
        KycApplication kyc = waitingWithTask(KycStatus.CHECKER_REVIEW);
        when(task.getId()).thenReturn("task-1");
        when(taskService.getVariable("task-1", "makerId")).thenReturn(MAKER_ID);
        return kyc;
    }

    private KycAuditLog savedAudit() {
        ArgumentCaptor<KycAuditLog> saved = ArgumentCaptor.forClass(KycAuditLog.class);
        verify(auditRepository).save(saved.capture());
        return saved.getValue();
    }

    private void nothingWasDecided() {
        verify(auditRepository, never()).save(any());
        verify(taskService, never()).complete(anyString(), anyMap());
    }

    // ---------- reading ----------

    @Test
    void queue_forMaker_returnsApplicationsInMakerReview() {
        when(kycRepository.findByStatusOrderByCreatedAtAsc(KycStatus.MAKER_REVIEW))
                .thenReturn(List.of(kyc(KycStatus.MAKER_REVIEW)));

        assertThat(reviewService.queue(ReviewStage.MAKER))
                .extracting(KycQueueItem::kycId).containsExactly(KYC_ID);
    }

    @Test
    void queue_forChecker_returnsApplicationsInCheckerReview() {
        when(kycRepository.findByStatusOrderByCreatedAtAsc(KycStatus.CHECKER_REVIEW))
                .thenReturn(List.of(kyc(KycStatus.CHECKER_REVIEW)));

        assertThat(reviewService.queue(ReviewStage.CHECKER)).hasSize(1);
    }

    @Test
    void detail_showsMaskedAadhaarAndCheckResults() {
        KycCheckResult check = new KycCheckResult();
        check.setId(1L);
        check.setCheckName("AGE_18_PLUS");
        check.setOutcome(CheckOutcome.PASS);
        check.setDetail("Age 30");
        when(kycRepository.findById(KYC_ID)).thenReturn(Optional.of(kyc(KycStatus.MAKER_REVIEW)));
        when(resultRepository.findByKycIdOrderByIdAsc(KYC_ID)).thenReturn(List.of(check));

        KycReviewDetail detail = reviewService.detail(KYC_ID);

        assertThat(detail.maskedAadhaar()).isEqualTo("XXXX-XXXX-0123");
        assertThat(detail.checks()).singleElement()
                .satisfies(c -> assertThat(c.outcome()).isEqualTo(CheckOutcome.PASS));
    }

    @Test
    void detail_forUnknownId_throwsNotFound() {
        when(kycRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reviewService.detail(99L))
                .isInstanceOf(KycNotFoundException.class)
                .hasMessageContaining("99");
    }

    // ---------- maker decision ----------

    @Test
    void sendToChecker_changesStatus_writesAudit_andCompletesTask() {
        KycApplication kyc = waitingForMaker();
        when(task.getId()).thenReturn("task-1");

        reviewService.makerDecision(KYC_ID, MAKER_ID, MAKER_NAME,
                new MakerDecisionRequest(MakerDecision.SEND_TO_CHECKER, null));

        assertThat(kyc.getStatus()).isEqualTo(KycStatus.CHECKER_REVIEW);
        assertThat(savedAudit().getAction()).isEqualTo(KycAuditAction.SENT_TO_CHECKER);
        verify(taskService).complete("task-1",
                Map.of("makerDecision", "SEND_TO_CHECKER", "makerId", MAKER_ID));
    }

    @Test
    void requestInfo_storesWhoAndWhy() {
        waitingForMaker();
        when(task.getId()).thenReturn("task-1");

        reviewService.makerDecision(KYC_ID, MAKER_ID, MAKER_NAME,
                new MakerDecisionRequest(MakerDecision.REQUEST_INFO, " Wrong parents' names "));

        KycAuditLog audit = savedAudit();
        assertThat(audit.getAction()).isEqualTo(KycAuditAction.INFO_REQUESTED);
        assertThat(audit.getActorId()).isEqualTo(MAKER_ID);
        assertThat(audit.getActorName()).isEqualTo(MAKER_NAME);
        assertThat(audit.getComment()).isEqualTo("Wrong parents' names");
        verify(taskService).complete("task-1",
                Map.of("makerDecision", "REQUEST_INFO", "makerId", MAKER_ID));
    }

    @Test
    void requestInfo_withoutComment_isRefused() {
        waitingForMaker();

        assertThatThrownBy(() -> reviewService.makerDecision(KYC_ID, MAKER_ID, MAKER_NAME,
                new MakerDecisionRequest(MakerDecision.REQUEST_INFO, " ")))
                .isInstanceOf(CommentRequiredException.class);
        nothingWasDecided();
    }

    @Test
    void makerDecision_whenNotInMakerReview_isRefused() {
        when(kycRepository.findById(KYC_ID)).thenReturn(Optional.of(kyc(KycStatus.APPROVED)));

        assertThatThrownBy(() -> reviewService.makerDecision(KYC_ID, MAKER_ID, MAKER_NAME,
                new MakerDecisionRequest(MakerDecision.SEND_TO_CHECKER, null)))
                .isInstanceOf(WrongReviewStageException.class);
        verifyNoInteractions(taskService);
    }

    // ---------- checker decision ----------

    @Test
    void approve_writesAudit_andCompletesTask() {
        waitingForChecker();

        reviewService.checkerDecision(KYC_ID, CHECKER_ID, CHECKER_NAME,
                new CheckerDecisionRequest(CheckerDecision.APPROVE, null));

        KycAuditLog audit = savedAudit();
        assertThat(audit.getAction()).isEqualTo(KycAuditAction.APPROVED);
        assertThat(audit.getActorName()).isEqualTo(CHECKER_NAME);
        verify(taskService).complete("task-1",
                Map.of("checkerDecision", "APPROVE", "checkerId", CHECKER_ID));
    }

    @Test
    void referBack_returnsApplicationToTheMaker() {
        KycApplication kyc = waitingForChecker();

        reviewService.checkerDecision(KYC_ID, CHECKER_ID, CHECKER_NAME,
                new CheckerDecisionRequest(CheckerDecision.REFER_BACK, "Please recheck the address"));

        assertThat(kyc.getStatus()).isEqualTo(KycStatus.MAKER_REVIEW);
        assertThat(savedAudit().getAction()).isEqualTo(KycAuditAction.REFERRED_BACK);
        verify(taskService).complete("task-1",
                Map.of("checkerDecision", "REFER_BACK", "checkerId", CHECKER_ID));
    }

    @Test
    void reject_withoutComment_isRefused() {
        waitingForChecker();

        assertThatThrownBy(() -> reviewService.checkerDecision(KYC_ID, CHECKER_ID, CHECKER_NAME,
                new CheckerDecisionRequest(CheckerDecision.REJECT, null)))
                .isInstanceOf(CommentRequiredException.class);
        nothingWasDecided();
    }

    @Test
    void checkerDecision_bySamePersonAsMaker_isRefused() {
        waitingForChecker();

        assertThatThrownBy(() -> reviewService.checkerDecision(KYC_ID, MAKER_ID, MAKER_NAME,
                new CheckerDecisionRequest(CheckerDecision.APPROVE, null)))
                .isInstanceOf(SameReviewerException.class);
        nothingWasDecided();
    }

    @Test
    void checkerDecision_beforeTheMakerHasDecided_isRefused() {
        when(kycRepository.findById(KYC_ID)).thenReturn(Optional.of(kyc(KycStatus.MAKER_REVIEW)));

        assertThatThrownBy(() -> reviewService.checkerDecision(KYC_ID, CHECKER_ID, CHECKER_NAME,
                new CheckerDecisionRequest(CheckerDecision.APPROVE, null)))
                .isInstanceOf(WrongReviewStageException.class);
        verifyNoInteractions(taskService);
    }
}