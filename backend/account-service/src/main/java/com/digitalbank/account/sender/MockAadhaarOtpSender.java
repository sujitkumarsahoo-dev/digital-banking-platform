package com.digitalbank.account.sender;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Writes the code to the log instead of calling UIDAI. Never log codes in production. */
@Slf4j
@Component
public class MockAadhaarOtpSender implements AadhaarOtpSender {

    @Override
    public void send(String aadhaarNumber, String code) {
        log.info("[MOCK AADHAAR SMS] for XXXX-XXXX-{}: Your Aadhaar verification code is {}",
                aadhaarNumber.substring(8), code);
    }
}