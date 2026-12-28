package com.digitalbank.account.service;

import com.digitalbank.account.dto.Customer;
import com.digitalbank.account.dto.KycResponse;
import com.digitalbank.account.dto.KycSubmitRequest;
import com.digitalbank.account.entity.IncomeSource;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycAuditAction;
import com.digitalbank.account.entity.KycAuditLog;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.entity.MaritalStatus;
import com.digitalbank.account.exception.AadhaarOtpException;
import com.digitalbank.account.exception.KycAlreadyExistsException;
import com.digitalbank.account.exception.KycNotAwaitingCustomerException;
import com.digitalbank.account.exception.KycNotFoundException;
import com.digitalbank.account.exception.UnderageException;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.KycAuditLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.operaton.bpm.engine.RuntimeService;
import org.operaton.bpm.engine.runtime.MessageCorrelationBuilder;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KycServiceTest {

    private static final Long USER_ID = 2L;
    private static final Customer AMIT = new Customer(USER_ID, "Amit Patel", "amit.patel@example.com");
    private static final String AADHAAR = "234567890123";
    private static final Long KYC_ID = 10L;
    private static final LocalDate ADULT = LocalDate.of(1995, 6, 15);

    @Mock KycApplicationRepository kycRepository;
    @Mock KycAuditLogRepository auditRepository;
    @Mock AadhaarOtpService aadhaarOtpService;
    @Mock RuntimeService runtimeService;
    @Mock(answer = Answers.RETURNS_SELF) MessageCorrelationBuilder correlation;

    @InjectMocks KycService kycService;

    private KycSubmitRequest request(LocalDate dateOfBirth, String pan) {
        return new KycSubmitRequest(dateOfBirth, "Rakesh Patel", "Sunita Patel", "12 MG Road",
                "560038", "Bengaluru", "Karnataka", AADHAAR, pan,
                MaritalStatus.SINGLE, false, IncomeSource.SALARY);
    }

    /** No earlier application, and save() sets an id like the real database does. */
    private void newApplicationCanBeSaved() {
        when(kycRepository.existsByUserIdAndStatusIn(eq(USER_ID), anyCollection())).thenReturn(false);
        when(kycRepository.save(any(KycApplication.class))).thenAnswer(inv -> {
            KycApplication kyc = inv.getArgument(0);
            kyc.setId(KYC_ID);
            return kyc;
        });
    }

    private KycApplication savedKyc() {
        ArgumentCaptor<KycApplication> saved = ArgumentCaptor.forClass(KycApplication.class);
        verify(kycRepository).save(saved.capture());
        return saved.getValue();
    }

    private KycApplication existingKyc(KycStatus status) {
        KycApplication kyc = new KycApplication();
        kyc.setId(KYC_ID);
        kyc.setUserId(USER_ID);
        kyc.setFatherName("Wrong Name");
        kyc.setAadhaarLast4("0123");
        kyc.setStatus(status);
        when(kycRepository.findFirstByUserIdOrderByCreatedAtDesc(USER_ID)).thenReturn(Optional.of(kyc));
        return kyc;
    }

    // ---------- submit ----------

    @Test
    void submit_adult_savesOnlyLastFourAadhaarDigits() {
        newApplicationCanBeSaved();

        KycResponse response = kycService.submit(AMIT, request(ADULT, "abcde1234f"));

        KycApplication saved = savedKyc();
        assertThat(saved.getAadhaarLast4()).isEqualTo("0123");
        assertThat(saved.getPan()).isEqualTo("ABCDE1234F");        // stored upper-case
        assertThat(saved.getUserId()).isEqualTo(USER_ID);
        assertThat(response.maskedAadhaar()).isEqualTo("XXXX-XXXX-0123");
    }

    @Test
    void submit_savesNameAndEmailFromTheToken() {
        newApplicationCanBeSaved();

        kycService.submit(AMIT, request(ADULT, null));

        KycApplication saved = savedKyc();
        assertThat(saved.getCustomerName()).isEqualTo("Amit Patel");
        assertThat(saved.getCustomerEmail()).isEqualTo("amit.patel@example.com");
    }

    @Test
    void submit_startsReviewWorkflowForTheSavedKyc() {
        newApplicationCanBeSaved();

        kycService.submit(AMIT, request(ADULT, null));

        verify(runtimeService).startProcessInstanceByKey("kyc-review", "10", Map.of("kycId", KYC_ID));
    }

    @Test
    void submit_blankPan_isStoredAsNull() {
        newApplicationCanBeSaved();

        KycResponse response = kycService.submit(AMIT, request(ADULT, ""));

        assertThat(response.panProvided()).isFalse();
    }

    @Test
    void submit_withoutVerifiedAadhaar_isRefused() {
        doThrow(AadhaarOtpException.notVerified()).when(aadhaarOtpService).useVerified(USER_ID, AADHAAR);

        assertThatThrownBy(() -> kycService.submit(AMIT, request(ADULT, null)))
                .isInstanceOf(AadhaarOtpException.class)
                .hasMessageContaining("verify your Aadhaar");
        verify(kycRepository, never()).save(any());
        verifyNoInteractions(runtimeService);
    }

    @Test
    void submit_under18_isRefused() {
        LocalDate seventeenYearsAgo = LocalDate.now().minusYears(17);

        assertThatThrownBy(() -> kycService.submit(AMIT, request(seventeenYearsAgo, null)))
                .isInstanceOf(UnderageException.class)
                .hasMessageContaining("visit a branch");
        verify(kycRepository, never()).save(any());
        verifyNoInteractions(runtimeService);
    }

    @Test
    void submit_exactly18Today_isAllowed() {
        newApplicationCanBeSaved();

        kycService.submit(AMIT, request(LocalDate.now().minusYears(18), null));

        verify(kycRepository).save(any(KycApplication.class));
    }

    @Test
    void submit_whenApplicationAlreadyExists_isRefused() {
        when(kycRepository.existsByUserIdAndStatusIn(eq(USER_ID), anyCollection())).thenReturn(true);

        assertThatThrownBy(() -> kycService.submit(AMIT, request(ADULT, null)))
                .isInstanceOf(KycAlreadyExistsException.class);
        verify(kycRepository, never()).save(any());
        verifyNoInteractions(aadhaarOtpService, runtimeService);
    }

    // ---------- resubmit ----------

    @Test
    void resubmit_correctsTheForm_writesAudit_andWakesTheWorkflow() {
        KycApplication kyc = existingKyc(KycStatus.INFO_REQUESTED);
        when(runtimeService.createMessageCorrelation("KycResubmitted")).thenReturn(correlation);

        kycService.resubmit(AMIT, request(ADULT, null));

        assertThat(kyc.getFatherName()).isEqualTo("Rakesh Patel");
        verify(aadhaarOtpService).useVerified(USER_ID, AADHAAR);
        ArgumentCaptor<KycAuditLog> audit = ArgumentCaptor.forClass(KycAuditLog.class);
        verify(auditRepository).save(audit.capture());
        assertThat(audit.getValue().getAction()).isEqualTo(KycAuditAction.RESUBMITTED);
        assertThat(audit.getValue().getActorId()).isEqualTo(USER_ID);
        verify(correlation).processInstanceBusinessKey("10");
        verify(correlation).correlate();
    }

    @Test
    void resubmit_whenBankDidNotAsk_isRefused() {
        KycApplication kyc = existingKyc(KycStatus.MAKER_REVIEW);

        assertThatThrownBy(() -> kycService.resubmit(AMIT, request(ADULT, null)))
                .isInstanceOf(KycNotAwaitingCustomerException.class);
        assertThat(kyc.getFatherName()).isEqualTo("Wrong Name");        // nothing changed
        verifyNoInteractions(auditRepository, aadhaarOtpService, runtimeService);
    }

    // ---------- my KYC ----------

    @Test
    void getMine_whenInfoIsRequested_showsTheMakersComment() {
        existingKyc(KycStatus.INFO_REQUESTED);
        KycAuditLog log = new KycAuditLog();
        log.setComment("Please correct the names.");
        when(auditRepository.findFirstByKycIdAndActionOrderByIdDesc(KYC_ID, KycAuditAction.INFO_REQUESTED))
                .thenReturn(Optional.of(log));

        assertThat(kycService.getMine(USER_ID).infoNeeded()).isEqualTo("Please correct the names.");
    }

    @Test
    void getMine_inOtherStatuses_showsNoComment() {
        existingKyc(KycStatus.MAKER_REVIEW);

        assertThat(kycService.getMine(USER_ID).infoNeeded()).isNull();
        verifyNoInteractions(auditRepository);
    }

    @Test
    void getMine_withNoApplication_throwsNotFound() {
        when(kycRepository.findFirstByUserIdOrderByCreatedAtDesc(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> kycService.getMine(USER_ID))
                .isInstanceOf(KycNotFoundException.class);
    }
}