package com.digitalbank.transaction.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
public class TransferCheckClient {

    private final InternalCaller caller;
    private final RestClient accountRestClient;

    public TransferCheckAnswer check(String customerToken, TransferCheck question) {
        return caller.post(accountRestClient, "account-service", "/internal/accounts/transfer-check",
                customerToken, question, TransferCheckAnswer.class);
    }
}