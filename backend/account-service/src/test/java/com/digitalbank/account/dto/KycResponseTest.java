package com.digitalbank.account.dto;

import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class KycResponseTest {

    private KycResponse responseFor(KycStatus status) {
        KycApplication kyc = new KycApplication();
        kyc.setAadhaarLast4("0123");
        kyc.setStatus(status);
        return KycResponse.from(kyc, null);
    }

    @Test
    void rejectedCustomer_isToldToVisitABranch() {
        assertThat(responseFor(KycStatus.REJECTED).message()).contains("not approved", "visit a branch");
    }

    @ParameterizedTest
    @EnumSource(KycStatus.class)
    void everyStatus_hasAMessage(KycStatus status) {
        assertThat(responseFor(status).message()).isNotBlank();
    }
}