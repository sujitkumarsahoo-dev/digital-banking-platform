package com.digitalbank.transaction.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** The code is tied to one transfer reference, so it can't approve another amount or receiver. */
@Component
@RequiredArgsConstructor
public class OtpClient {

    private static final String PURPOSE = "TRANSFER";

    private final InternalCaller caller;
    private final RestClient authRestClient;

    public void sendTransferCode(String customerToken, String reference) {
        caller.send(authRestClient, "auth-service", "/internal/otp/send",
                customerToken, Map.of("purpose", PURPOSE, "context", reference));
    }
}