package com.digitalbank.account.service;

import com.digitalbank.account.client.OtpClient;
import com.digitalbank.account.dto.AddPayeeRequest;
import com.digitalbank.account.dto.PayeeCodeRequest;
import com.digitalbank.account.dto.PayeePreview;
import com.digitalbank.account.dto.PayeeResponse;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.Beneficiary;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.exception.OtpException;
import com.digitalbank.account.exception.PayeeException;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.BeneficiaryRepository;
import com.digitalbank.account.repository.KycApplicationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BeneficiaryServiceTest {

    private static final Long RIYA = 3L;
    private static final Long AMIT = 2L;
    private static final String AMIT_ACCOUNT = "500100000001";
    private static final String TOKEN = "customer-token";
    private static final PayeeCodeRequest CODE_REQUEST = new PayeeCodeRequest(AMIT_ACCOUNT, "SKSB0000001");
    private static final AddPayeeRequest ADD_REQUEST = new AddPayeeRequest(AMIT_ACCOUNT, "Amit", "123456");

    @Mock BeneficiaryRepository beneficiaryRepository;
    @Mock AccountRepository accountRepository;
    @Mock KycApplicationRepository kycRepository;
    @Mock OtpClient otpClient;
    @InjectMocks BeneficiaryService service;

    // ---------- step 1: the code ----------

    @Test
    void sendCode_showsTheNamePartlyHidden() {
        accountOf(AMIT);
        amitHasAName();

        PayeePreview preview = service.sendCode(RIYA, TOKEN, CODE_REQUEST);

        assertThat(preview.name()).isEqualTo("A*** P****");
        verify(otpClient).sendPayeeCode(TOKEN, AMIT_ACCOUNT);
    }

    @Test
    void anotherBank_isRefused() {
        assertThatThrownBy(() -> service.sendCode(RIYA, TOKEN, new PayeeCodeRequest(AMIT_ACCOUNT, "ABCD0000001")))
                .isInstanceOf(PayeeException.class)
                .hasMessageContaining("our own bank");
        verifyNoInteractions(otpClient);
    }

    @Test
    void unknownAccount_isRefused() {
        when(accountRepository.findByAccountNumber(AMIT_ACCOUNT)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sendCode(RIYA, TOKEN, CODE_REQUEST))
                .hasMessage("Receiver account not found.");
        verifyNoInteractions(otpClient);
    }

    @Test
    void ownAccount_neverNeedsToBeAdded() {
        accountOf(RIYA);

        assertThatThrownBy(() -> service.sendCode(RIYA, TOKEN, CODE_REQUEST))
                .hasMessageContaining("your own account");
        verifyNoInteractions(otpClient);
    }

    @Test
    void samePayeeTwice_isRefused() {
        accountOf(AMIT);
        when(beneficiaryRepository.existsByUserIdAndAccountNumber(RIYA, AMIT_ACCOUNT)).thenReturn(true);

        assertThatThrownBy(() -> service.sendCode(RIYA, TOKEN, CODE_REQUEST))
                .hasMessageContaining("already saved");
        verifyNoInteractions(otpClient);
    }

    // ---------- step 2: saving ----------

    @Test
    void rightCode_savesThePayee_andTheFullLimitOpensAfterThirtyMinutes() {
        accountOf(AMIT);
        amitHasAName();
        when(beneficiaryRepository.save(any(Beneficiary.class))).thenAnswer(call -> call.getArgument(0));

        PayeeResponse saved = service.add(RIYA, TOKEN, ADD_REQUEST);

        verify(otpClient).checkPayeeCode(TOKEN, AMIT_ACCOUNT, "123456");
        assertThat(saved.nickname()).isEqualTo("Amit");
        assertThat(saved.name()).isEqualTo("A*** P****");
        assertThat(Duration.between(saved.addedAt(), saved.fullLimitFrom())).isEqualTo(Duration.ofMinutes(30));
    }

    @Test
    void wrongCode_savesNothing() {
        accountOf(AMIT);
        doThrow(new OtpException(HttpStatus.BAD_REQUEST, "Invalid or expired code."))
                .when(otpClient).checkPayeeCode(TOKEN, AMIT_ACCOUNT, "123456");

        assertThatThrownBy(() -> service.add(RIYA, TOKEN, ADD_REQUEST)).isInstanceOf(OtpException.class);
        verify(beneficiaryRepository, never()).save(any());
    }

    // ---------- deleting ----------

    @Test
    void someoneElsesPayee_cannotBeDeleted() {
        when(beneficiaryRepository.findByIdAndUserId(7L, RIYA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(RIYA, 7L)).hasMessage("Payee not found.");
        verify(beneficiaryRepository, never()).delete(any());
    }

    // ---------- helpers ----------

    private void accountOf(Long userId) {
        Account account = new Account();
        account.setAccountNumber(AMIT_ACCOUNT);
        account.setUserId(userId);
        account.setStatus(AccountStatus.ACTIVE);
        when(accountRepository.findByAccountNumber(AMIT_ACCOUNT)).thenReturn(Optional.of(account));
    }

    private void amitHasAName() {
        KycApplication kyc = new KycApplication();
        kyc.setCustomerName("Amit Patel");
        when(kycRepository.findByUserIdInAndStatus(List.of(AMIT), KycStatus.APPROVED)).thenReturn(List.of(kyc));
    }
}