package com.digitalbank.account.service;

import com.digitalbank.account.dto.KycResponse;
import com.digitalbank.account.dto.KycSubmitRequest;
import com.digitalbank.account.entity.IncomeSource;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.entity.MaritalStatus;
import com.digitalbank.account.exception.KycAlreadyExistsException;
import com.digitalbank.account.exception.KycNotFoundException;
import com.digitalbank.account.exception.UnderageException;
import com.digitalbank.account.repository.KycApplicationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.operaton.bpm.engine.RuntimeService;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KycServiceTest {

    private static final Long USER_ID = 2L;
    private static final String NAME = "Amit Patel";
    private static final Long KYC_ID = 10L;
    private static final LocalDate ADULT = LocalDate.of(1995, 6, 15);

    @Mock KycApplicationRepository kycRepository;
    @Mock RuntimeService runtimeService;

    @InjectMocks KycService kycService;

    private KycSubmitRequest request(LocalDate dateOfBirth, String pan) {
        return new KycSubmitRequest(dateOfBirth, "Rakesh Patel", "Sunita Patel", "12 MG Road",
                "560038", "Bengaluru", "Karnataka", "234567890123", pan,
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

    @Test
    void submit_adult_savesOnlyLastFourAadhaarDigits() {
        newApplicationCanBeSaved();

        KycResponse response = kycService.submit(USER_ID, NAME, request(ADULT, "abcde1234f"));

        KycApplication saved = savedKyc();
        assertThat(saved.getAadhaarLast4()).isEqualTo("0123");
        assertThat(saved.getPan()).isEqualTo("ABCDE1234F");        // stored upper-case
        assertThat(saved.getUserId()).isEqualTo(USER_ID);
        assertThat(response.maskedAadhaar()).isEqualTo("XXXX-XXXX-0123");
    }

    @Test
    void submit_savesCustomerNameForTheReviewer() {
        newApplicationCanBeSaved();

        kycService.submit(USER_ID, NAME, request(ADULT, null));

        assertThat(savedKyc().getCustomerName()).isEqualTo(NAME);
    }

    @Test
    void submit_startsReviewWorkflowForTheSavedKyc() {
        newApplicationCanBeSaved();

        kycService.submit(USER_ID, NAME, request(ADULT, null));

        verify(runtimeService).startProcessInstanceByKey("kyc-review", "10", Map.of("kycId", KYC_ID));
    }

    @Test
    void submit_blankPan_isStoredAsNull() {
        newApplicationCanBeSaved();

        KycResponse response = kycService.submit(USER_ID, NAME, request(ADULT, ""));

        assertThat(response.panProvided()).isFalse();
    }

    @Test
    void submit_under18_isRefused() {
        LocalDate seventeenYearsAgo = LocalDate.now().minusYears(17);

        assertThatThrownBy(() -> kycService.submit(USER_ID, NAME, request(seventeenYearsAgo, null)))
                .isInstanceOf(UnderageException.class)
                .hasMessageContaining("visit a branch");
        verify(kycRepository, never()).save(any());
        verifyNoInteractions(runtimeService);
    }

    @Test
    void submit_exactly18Today_isAllowed() {
        newApplicationCanBeSaved();

        kycService.submit(USER_ID, NAME, request(LocalDate.now().minusYears(18), null));

        verify(kycRepository).save(any(KycApplication.class));
    }

    @Test
    void submit_whenApplicationAlreadyExists_isRefused() {
        when(kycRepository.existsByUserIdAndStatusIn(eq(USER_ID), anyCollection())).thenReturn(true);

        assertThatThrownBy(() -> kycService.submit(USER_ID, NAME, request(ADULT, null)))
                .isInstanceOf(KycAlreadyExistsException.class);
        verify(kycRepository, never()).save(any());
        verifyNoInteractions(runtimeService);
    }

    @Test
    void getMine_withNoApplication_throwsNotFound() {
        when(kycRepository.findFirstByUserIdOrderByCreatedAtDesc(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> kycService.getMine(USER_ID))
                .isInstanceOf(KycNotFoundException.class);
    }
}