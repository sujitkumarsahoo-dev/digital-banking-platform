package com.digitalbank.transaction.service;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ResultMailerTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final ResultMailer mailer = new ResultMailer(mailSender);

    @Test
    void success_saysThatTheMoneyMoved() {
        SimpleMailMessage email = send(withdrawal(TransactionStatus.SUCCESS, null));

        assertThat(email.getTo()).containsExactly("riya@example.com");
        assertThat(email.getSubject()).isEqualTo("Your withdrawal was successful");
        assertThat(email.getText()).contains("₹500 was withdrawn from your account.", "TXN1");
    }

    @Test
    void cancelled_saysThatNoMoneyWasTaken() {
        SimpleMailMessage email = send(withdrawal(TransactionStatus.FAILED,
                "Your withdrawal was cancelled. No money was taken. You can try again."));

        assertThat(email.getSubject()).isEqualTo("Your withdrawal was cancelled");
        assertThat(email.getText()).contains("No money was taken");
    }

    @Test
    void noEmailAddress_sendsNothing() {
        BankTransaction old = withdrawal(TransactionStatus.SUCCESS, null);
        old.setCustomerEmail(null);

        mailer.send(old);

        verifyNoInteractions(mailSender);
    }

    @Test
    void mailServerDown_isNotAnErrorForTheTransaction() {
        doThrow(new MailSendException("down")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatCode(() -> mailer.send(withdrawal(TransactionStatus.SUCCESS, null))).doesNotThrowAnyException();
    }

    private SimpleMailMessage send(BankTransaction transaction) {
        mailer.send(transaction);
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        return captor.getValue();
    }

    private BankTransaction withdrawal(TransactionStatus status, String reason) {
        BankTransaction transaction = new BankTransaction();
        transaction.setReference("TXN1");
        transaction.setType(TransactionType.WITHDRAWAL);
        transaction.setAmount(new BigDecimal("500"));
        transaction.setStatus(status);
        transaction.setFailureReason(reason);
        transaction.setCustomerEmail("riya@example.com");
        return transaction;
    }
}