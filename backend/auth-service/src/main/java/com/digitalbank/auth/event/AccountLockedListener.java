package com.digitalbank.auth.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.format.DateTimeFormatter;

@Slf4j
@Component
@RequiredArgsConstructor
public class AccountLockedListener {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    /** Runs only after the lock is committed to the database. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void donAccountLocked(AccountLockedEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(event.email());
        message.setSubject("Your Digital Bank account has been locked");
        message.setText("""
                We locked your account after 5 failed sign-in attempts.

                It will unlock automatically on %s, or you can unlock it now with a one-time code.

                If this wasn't you, change your password after unlocking.
                """.formatted(event.lockedUntil().format(FORMAT)));
        try {
            mailSender.send(message);
        } catch (MailException e) {
            log.warn("Could not send lock alert to {}", event.email(), e);   // the lock still stands
        }
    }
}