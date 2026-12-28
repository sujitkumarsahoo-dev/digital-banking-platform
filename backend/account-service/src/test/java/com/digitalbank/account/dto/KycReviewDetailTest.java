package com.digitalbank.account.dto;

import com.digitalbank.account.entity.CheckOutcome;
import com.digitalbank.account.entity.KycApplication;
import com.digitalbank.account.entity.KycCheckResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class KycReviewDetailTest {

    private KycCheckResult result(String name, CheckOutcome outcome) {
        KycCheckResult result = new KycCheckResult();
        result.setCheckName(name);
        result.setOutcome(outcome);
        return result;
    }

    @Test
    void afterResubmission_onlyTheLatestResultOfEachCheckIsShown() {
        List<KycCheckResult> oldestFirst = List.of(
                result("AGE_18_PLUS", CheckOutcome.PASS),
                result("PAN_FORMAT", CheckOutcome.FAIL),
                result("AGE_18_PLUS", CheckOutcome.PASS),
                result("PAN_FORMAT", CheckOutcome.PASS));

        KycReviewDetail detail = KycReviewDetail.from(new KycApplication(), oldestFirst, List.of());

        assertThat(detail.checks()).extracting(KycCheckView::name)
                .containsExactly("AGE_18_PLUS", "PAN_FORMAT");
        assertThat(detail.checks()).extracting(KycCheckView::outcome)
                .containsOnly(CheckOutcome.PASS);
    }
}