package com.digitalbank.auth.sender;

import com.digitalbank.auth.entity.OtpChannel;
import com.digitalbank.auth.entity.OtpPurpose;

public interface OtpSender {
    OtpChannel channel();
    void send(String destination, String code, OtpPurpose purpose);
}