package com.digitalbank.transaction.client;

import com.digitalbank.transaction.entity.BankTransaction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
public class OutcomeClient {

    private final InternalCaller caller;
    private final RestClient accountRestClient;

    /** Uses only our service token: the customer isn't there when the repair job runs. */
    public OutcomeAnswer ask(BankTransaction transaction) {
        return caller.post(accountRestClient, "account-service", "/internal/accounts/movements/outcome",
                null, OutcomeQuestion.about(transaction), OutcomeAnswer.class);
    }
}