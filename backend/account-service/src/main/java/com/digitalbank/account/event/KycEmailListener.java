package com.digitalbank.account.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class KycEmailListener {

    private final JavaMailSender mailSender;
    private final String from;

    public KycEmailListener(JavaMailSender mailSender, @Value("${app.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    /** Runs only after the new status is committed to the database. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(KycStatusChangedEvent event) {
        if (event.customerEmail() == null) {
            log.warn("No email address for KYC application {}", event.kycId());
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(event.customerEmail());
        message.setSubject(subject(event));
        message.setText("Dear " + event.customerName() + ",\n\n" + body(event) + "\n\nDigital Bank");
        try {
            mailSender.send(message);
        } catch (MailException e) {
            // The decision still stands; the customer can also see it in the app
            log.warn("Could not send the {} email for KYC application {}", event.status(), event.kycId(), e);
        }
    }

    private String subject(KycStatusChangedEvent event) {
        return switch (event.status()) {
            case INFO_REQUESTED -> "Action needed: please correct your KYC details";
            case APPROVED -> "Your KYC is approved";
            case REJECTED -> "Your KYC was not approved";
            case EXPIRED -> "Your KYC request has expired";
            default -> throw new IllegalArgumentException("No email for status " + event.status());
        };
    }

    private String body(KycStatusChangedEvent event) {
        return switch (event.status()) {
            case INFO_REQUESTED -> "We need a correction before we can continue with your KYC:\n\n"
                    + event.infoNeeded() + "\n\nPlease sign in and submit your details again within 30 days.";
            case APPROVED -> "Your KYC is approved. You can now sign in and open an account.";
            case REJECTED -> "We could not approve your KYC. Please visit a branch with your original documents.";
            case EXPIRED -> "We didn't receive your corrected details within 30 days, so your KYC request "
                    + "has expired. Please sign in and submit it again.";
            default -> throw new IllegalArgumentException("No email for status " + event.status());
        };
    }
}