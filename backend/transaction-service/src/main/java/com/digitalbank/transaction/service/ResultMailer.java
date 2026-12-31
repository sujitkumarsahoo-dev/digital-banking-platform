package com.digitalbank.transaction.service;

import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.util.Rupees;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Tells the customer the result of a transaction that was PENDING on their screen. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ResultMailer {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    /** Call it only after the result is saved. A failed email never changes the result. */
    public void send(BankTransaction transaction) {
        if (transaction.getCustomerEmail() == null) {
            log.info("No email address for {}, so no email was sent", transaction.getReference());
            return;
        }
        boolean success = transaction.getStatus() == TransactionStatus.SUCCESS;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(transaction.getCustomerEmail());
        message.setSubject("Your " + transaction.getType().name().toLowerCase()
                + (success ? " was successful" : " was cancelled"));
        message.setText("""
                Hello,

                %s

                Amount: %s
                Reference: %s

                If you didn't ask for this, please contact us.
                """.formatted(TransactionResponse.from(transaction).message(),
                Rupees.format(transaction.getAmount()), transaction.getReference()));
        try {
            mailSender.send(message);
        } catch (MailException ex) {
            log.warn("Could not send the result email for {}: {}", transaction.getReference(), ex.getMessage());
        }
    }
}