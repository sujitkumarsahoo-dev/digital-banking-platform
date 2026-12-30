package com.digitalbank.account.service;

import com.digitalbank.account.dto.TransferCheckRequest;
import com.digitalbank.account.dto.TransferCheckResult;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.BeneficiaryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferCheckPeopleTest {

    private static final Long RIYA = 3L;
    private static final Long AMIT = 2L;
    private static final String FROM = "500100000003";
    private static final String TO = "500100000001";

    @Mock AccountRepository accountRepository;
    @Mock BeneficiaryRepository beneficiaryRepository;
    @Mock BeneficiaryService beneficiaryService;
    @InjectMocks TransferCheckService service;

    @Test
    void theAnswer_namesTheReceiverAndTheSender() {
        Account riya = account(FROM, RIYA);
        riya.setBalance(new BigDecimal("5000"));
        Account amit = account(TO, AMIT);
        when(accountRepository.findByAccountNumberAndUserId(FROM, RIYA)).thenReturn(Optional.of(riya));
        when(accountRepository.findByAccountNumber(TO)).thenReturn(Optional.of(amit));
        when(beneficiaryRepository.findByUserIdAndAccountNumber(RIYA, TO)).thenReturn(Optional.empty());
        when(beneficiaryService.maskedNameOf(amit)).thenReturn("A*** P****");
        when(beneficiaryService.maskedNameOf(riya)).thenReturn("R*** S*****");

        TransferCheckResult result = service.check(RIYA,
                new TransferCheckRequest(FROM, TO, new BigDecimal("500")));

        assertThat(result.receiverUserId()).isEqualTo(AMIT);
        assertThat(result.receiverName()).isEqualTo("A*** P****");
        assertThat(result.senderName()).isEqualTo("R*** S*****");
    }

    private Account account(String number, Long userId) {
        Account account = new Account();
        account.setAccountNumber(number);
        account.setUserId(userId);
        account.setStatus(AccountStatus.ACTIVE);
        return account;
    }
}