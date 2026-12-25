package com.digitalbank.account.workflow;

import com.digitalbank.account.entity.CheckOutcome;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycCheckResult;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.KycCheckResultRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.operaton.bpm.engine.delegate.DelegateExecution;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KycAutoCheckDelegateTest {

    @Mock KycApplicationRepository kycRepository;
    @Mock KycCheckResultRepository resultRepository;
    @Mock DelegateExecution execution;

    @InjectMocks KycAutoCheckDelegate delegate;

    private final KycApplication kyc = new KycApplication();

    private List<CheckOutcome> run(String pan, String pincode) {
        kyc.setDateOfBirth(LocalDate.of(1995, 6, 15));
        kyc.setPan(pan);
        kyc.setPincode(pincode);
        when(execution.getVariable("kycId")).thenReturn(10L);
        when(kycRepository.findById(10L)).thenReturn(Optional.of(kyc));

        delegate.execute(execution);

        ArgumentCaptor<KycCheckResult> saved = ArgumentCaptor.forClass(KycCheckResult.class);
        verify(resultRepository, times(3)).save(saved.capture());
        return saved.getAllValues().stream().map(KycCheckResult::getOutcome).toList();
    }

    @Test
    void validDetails_passAllChecks_andGoToMaker() {
        assertThat(run("ABCDE1234F", "560038"))
                .containsExactly(CheckOutcome.PASS, CheckOutcome.PASS, CheckOutcome.PASS);
        assertThat(kyc.getStatus()).isEqualTo(KycStatus.MAKER_REVIEW);
    }

    @Test
    void failedCheck_isRecorded_butStillGoesToMaker() {
        assertThat(run(null, "12"))
                .containsExactly(CheckOutcome.PASS, CheckOutcome.SKIPPED, CheckOutcome.FAIL);
        assertThat(kyc.getStatus()).isEqualTo(KycStatus.MAKER_REVIEW);
    }
}