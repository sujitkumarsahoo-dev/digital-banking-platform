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

import static com.digitalbank.account.entity.CheckOutcome.FAIL;
import static com.digitalbank.account.entity.CheckOutcome.PASS;
import static com.digitalbank.account.entity.CheckOutcome.SKIPPED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KycAutoCheckDelegateTest {

    private static final String PAN = "ABCDE1234F";

    @Mock KycApplicationRepository kycRepository;
    @Mock KycCheckResultRepository resultRepository;
    @Mock PanRegistry panRegistry;
    @Mock DelegateExecution execution;

    @InjectMocks KycAutoCheckDelegate delegate;

    private final KycApplication kyc = new KycApplication();

    /** Runs the step and returns the outcomes: age, PAN format, pincode, PAN registry, name match. */
    private List<CheckOutcome> run(String pan, String pincode) {
        kyc.setId(10L);
        kyc.setCustomerName("Amit Patel");
        kyc.setDateOfBirth(LocalDate.of(1995, 6, 15));
        kyc.setPan(pan);
        kyc.setPincode(pincode);
        when(execution.getVariable("kycId")).thenReturn(10L);
        when(kycRepository.findById(10L)).thenReturn(Optional.of(kyc));

        delegate.execute(execution);

        ArgumentCaptor<KycCheckResult> saved = ArgumentCaptor.forClass(KycCheckResult.class);
        verify(resultRepository, times(5)).save(saved.capture());
        return saved.getAllValues().stream().map(KycCheckResult::getOutcome).toList();
    }

    @Test
    void validDetails_passAllChecks_ignoringCapitalsAndExtraSpaces() {
        when(panRegistry.findHolderName(PAN)).thenReturn(Optional.of("AMIT  PATEL "));

        assertThat(run(PAN, "560038")).containsExactly(PASS, PASS, PASS, PASS, PASS);
        assertThat(kyc.getStatus()).isEqualTo(KycStatus.MAKER_REVIEW);
    }

    @Test
    void withoutPan_panChecksAreSkipped_andItStillGoesToMaker() {
        assertThat(run(null, "12")).containsExactly(PASS, SKIPPED, FAIL, SKIPPED, SKIPPED);
        assertThat(kyc.getStatus()).isEqualTo(KycStatus.MAKER_REVIEW);
        verifyNoInteractions(panRegistry);
    }

    @Test
    void unknownPan_failsRegistryCheck_andSkipsNameMatch() {
        when(panRegistry.findHolderName(PAN)).thenReturn(Optional.empty());

        assertThat(run(PAN, "560038")).containsExactly(PASS, PASS, PASS, FAIL, SKIPPED);
    }

    @Test
    void panOfAnotherPerson_failsNameMatch() {
        when(panRegistry.findHolderName(PAN)).thenReturn(Optional.of("RIYA SHARMA"));

        assertThat(run(PAN, "560038")).containsExactly(PASS, PASS, PASS, PASS, FAIL);
        assertThat(kyc.getStatus()).isEqualTo(KycStatus.MAKER_REVIEW);
    }
}