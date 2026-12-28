package com.digitalbank.account.sender;

/** Sends a code to the mobile linked with an Aadhaar. A real UIDAI client can replace the mock later. */
public interface AadhaarOtpSender {

    void send(String aadhaarNumber, String code);
}