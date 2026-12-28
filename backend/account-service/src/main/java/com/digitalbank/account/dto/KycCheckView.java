package com.digitalbank.account.dto;

import com.digitalbank.account.entity.CheckOutcome;
import com.digitalbank.account.entity.KycCheckResult;

/** overriddenTo is empty unless the maker changed the result. */
public record KycCheckView(Long checkId, String name, CheckOutcome outcome, CheckOutcome overriddenTo,
                           String detail) {

    public static KycCheckView from(KycCheckResult result) {
        return new KycCheckView(result.getId(), result.getCheckName(), result.getOutcome(),
                result.getOverriddenOutcome(), result.getDetail());
    }
}