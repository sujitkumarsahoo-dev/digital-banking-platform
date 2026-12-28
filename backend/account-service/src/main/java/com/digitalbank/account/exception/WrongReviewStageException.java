package com.digitalbank.account.exception;

import com.digitalbank.account.entity.ReviewStage;

public class WrongReviewStageException extends RuntimeException {
    public WrongReviewStageException(Long kycId, ReviewStage stage) {
        super("KYC application " + kycId + " is not waiting for the " + stage.name().toLowerCase() + ".");
    }
}