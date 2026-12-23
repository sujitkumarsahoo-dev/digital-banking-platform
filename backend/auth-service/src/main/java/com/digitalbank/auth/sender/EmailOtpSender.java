package com.digitalbank.auth.sender;

import com.digitalbank.auth.entity.OtpChannel;
import com.digitalbank.auth.entity.OtpPurpose;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmailOtpSender implements OtpSender {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    @Value("${app.otp.expiry-minutes}")
    private long expiryMinutes;

    @Override
    public OtpChannel channel() {
        return OtpChannel.EMAIL;
    }

    @Override
    public void send(String destination, String code, OtpPurpose purpose) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(destination);
        message.setSubject("Your Digital Bank verification code");
        message.setText("Your verification code is " + code + ". It expires in " + expiryMinutes + " minutes.\n\n"
                + "Never share this code with anyone, including bank staff.");
        mailSender.send(message);
    }
}