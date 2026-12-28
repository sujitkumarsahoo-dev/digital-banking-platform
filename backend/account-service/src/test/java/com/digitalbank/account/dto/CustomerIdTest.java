package com.digitalbank.account.dto;

import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CustomerIdTest {

    private KycApplication application(Long kycId, Long userId) {
        KycApplication kyc = new KycApplication();
        kyc.setId(kycId);
        kyc.setUserId(userId);
        kyc.setStatus(KycStatus.EXPIRED);
        return kyc;
    }

    @Test
    void isMadeFromTheUserId() {
        assertThat(CustomerId.of(9L)).isEqualTo("10000009");
    }

    @Test
    void twoApplicationsOfOneCustomer_haveTheSameCustomerId() {
        KycResponse first = KycResponse.from(application(4L, 9L), null);
        KycResponse second = KycResponse.from(application(6L, 9L), null);

        assertThat(first.kycId()).isNotEqualTo(second.kycId());
        assertThat(first.customerId()).isEqualTo(second.customerId());
    }
}