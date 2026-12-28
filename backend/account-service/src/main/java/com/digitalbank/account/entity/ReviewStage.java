package com.digitalbank.account.entity;

/** Who reviews now, and the KYC status that means "waiting for them". */
public enum ReviewStage {

    MAKER(KycStatus.MAKER_REVIEW),
    CHECKER(KycStatus.CHECKER_REVIEW);

    private final KycStatus status;

    ReviewStage(KycStatus status) {
        this.status = status;
    }

    public KycStatus status() {
        return status;
    }
}