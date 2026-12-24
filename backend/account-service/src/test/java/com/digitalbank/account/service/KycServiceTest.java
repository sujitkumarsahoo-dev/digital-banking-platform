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

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KycServiceTest {

    private static final Long USER_ID = 2L;

    @Mock KycApplicationRepository kycRepository;

    @InjectMocks KycService kycService;

    private KycSubmitRequest request(LocalDate dateOfBirth, String pan) {
        return new KycSubmitRequest(dateOfBirth, "Rakesh Patel", "Sunita Patel", "12 MG Road",
                "560038", "Bengaluru", "Karnataka", "234567890123", pan,
                MaritalStatus.SINGLE, false, IncomeSource.SALARY);
    }

    @Test
    void submit_adult_savesOnlyLastFourAadhaarDigits() {
        when(kycRepository.existsByUserIdAndStatusIn(eq(USER_ID), anyCollection())).thenReturn(false);
        when(kycRepository.save(any(KycApplication.class))).thenAnswer(inv -> inv.getArgument(0));

        KycResponse response = kycService.submit(USER_ID, request(LocalDate.of(1995, 6, 15), "abcde1234f"));

        ArgumentCaptor<KycApplication> saved = ArgumentCaptor.forClass(KycApplication.class);
        verify(kycRepository).save(saved.capture());
        assertThat(saved.getValue().getAadhaarLast4()).isEqualTo("0123");
        assertThat(saved.getValue().getPan()).isEqualTo("ABCDE1234F");        // stored upper-case
        assertThat(saved.getValue().getStatus()).isEqualTo(KycStatus.SUBMITTED);
        assertThat(saved.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(response.maskedAadhaar()).isEqualTo("XXXX-XXXX-0123");
    }

    @Test
    void submit_blankPan_isStoredAsNull() {
        when(kycRepository.existsByUserIdAndStatusIn(eq(USER_ID), anyCollection())).thenReturn(false);
        when(kycRepository.save(any(KycApplication.class))).thenAnswer(inv -> inv.getArgument(0));

        KycResponse response = kycService.submit(USER_ID, request(LocalDate.of(1995, 6, 15), ""));

        assertThat(response.panProvided()).isFalse();
    }

    @Test
    void submit_under18_isRefused() {
        LocalDate seventeenYearsAgo = LocalDate.now().minusYears(17);

        assertThatThrownBy(() -> kycService.submit(USER_ID, request(seventeenYearsAgo, null)))
                .isInstanceOf(UnderageException.class);
        verify(kycRepository, never()).save(any());
    }

    @Test
    void submit_exactly18Today_isAllowed() {
        when(kycRepository.existsByUserIdAndStatusIn(eq(USER_ID), anyCollection())).thenReturn(false);
        when(kycRepository.save(any(KycApplication.class))).thenAnswer(inv -> inv.getArgument(0));

        kycService.submit(USER_ID, request(LocalDate.now().minusYears(18), null));

        verify(kycRepository).save(any(KycApplication.class));
    }

    @Test
    void submit_whenApplicationAlreadyExists_isRefused() {
        when(kycRepository.existsByUserIdAndStatusIn(eq(USER_ID), anyCollection())).thenReturn(true);

        assertThatThrownBy(() -> kycService.submit(USER_ID, request(LocalDate.of(1995, 6, 15), null)))
                .isInstanceOf(KycAlreadyExistsException.class);
        verify(kycRepository, never()).save(any());
    }

    @Test
    void getMine_withNoApplication_throwsNotFound() {
        when(kycRepository.findFirstByUserIdOrderByCreatedAtDesc(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> kycService.getMine(USER_ID))
                .isInstanceOf(KycNotFoundException.class);
    }
}