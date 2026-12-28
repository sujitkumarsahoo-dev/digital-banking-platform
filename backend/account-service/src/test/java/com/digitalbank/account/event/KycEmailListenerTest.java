package com.digitalbank.account.event;

import com.digitalbank.account.entity.KycStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class KycEmailListenerTest {

    private static final String EMAIL = "neha.rao@example.com";

    @Mock JavaMailSender mailSender;

    private KycEmailListener listener;

    @BeforeEach
    void setUp() {
        listener = new KycEmailListener(mailSender, "no-reply@digitalbank.local");
    }

    private KycStatusChangedEvent event(String email, KycStatus status, String infoNeeded) {
        return new KycStatusChangedEvent(10L, "Neha Rao", email, status, infoNeeded);
    }

    private SimpleMailMessage sentMessage() {
        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(message.capture());
        return message.getValue();
    }

    @ParameterizedTest
    @EnumSource(value = KycStatus.class, names = {"INFO_REQUESTED", "APPROVED", "REJECTED", "EXPIRED"})
    void everyFinalStep_sendsAnEmailToTheCustomer(KycStatus status) {
        listener.onStatusChanged(event(EMAIL, status, "Correct your PAN"));

        SimpleMailMessage message = sentMessage();
        assertThat(message.getTo()).containsExactly(EMAIL);
        assertThat(message.getSubject()).isNotBlank();
        assertThat(message.getText()).contains("Dear Neha Rao");
    }

    @Test
    void infoRequested_tellsTheCustomerWhatToCorrect() {
        listener.onStatusChanged(event(EMAIL, KycStatus.INFO_REQUESTED, "Please enter your own PAN."));

        assertThat(sentMessage().getText()).contains("Please enter your own PAN.");
    }

    @Test
    void withoutEmailAddress_nothingIsSent() {
        listener.onStatusChanged(event(null, KycStatus.APPROVED, null));

        verifyNoInteractions(mailSender);
    }

    @Test
    void whenTheMailServerIsDown_noErrorIsThrown() {
        doThrow(new MailSendException("down")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThatCode(() -> listener.onStatusChanged(event(EMAIL, KycStatus.APPROVED, null)))
                .doesNotThrowAnyException();
    }
}