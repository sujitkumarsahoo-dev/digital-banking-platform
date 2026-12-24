package com.digitalbank.auth.sender;

import com.digitalbank.auth.entity.OtpChannel;
import com.digitalbank.auth.entity.OtpPurpose;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Stand-in for a real SMS gateway: writes the message to the log. Never log codes in production. */
@Slf4j
@Component
public class MockSmsOtpSender implements OtpSender {

    @Override
    public OtpChannel channel() {
        return OtpChannel.SMS;
    }

    @Override
    public void send(String destination, String code, OtpPurpose purpose) {
        log.info("[MOCK SMS] to {}: Your Digital Bank code is {} ({})", destination, code, purpose);
    }
}