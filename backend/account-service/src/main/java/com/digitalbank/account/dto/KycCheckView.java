package com.digitalbank.account.dto;

import com.digitalbank.account.entity.CheckOutcome;
import com.digitalbank.account.entity.KycCheckResult;

public record KycCheckView(Long checkId, String name, CheckOutcome outcome, String detail) {

    public static KycCheckView from(KycCheckResult result) {
        return new KycCheckView(result.getId(), result.getCheckName(), result.getOutcome(), result.getDetail());
    }
}