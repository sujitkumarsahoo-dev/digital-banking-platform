package com.digitalbank.account.dto;

import com.digitalbank.account.entity.KycApplication;

import java.time.LocalDateTime;

/** One row in the maker's or checker's queue. */
public record KycQueueItem(Long id, Long userId, String customerName, String city, boolean pep,
                           LocalDateTime submittedAt) {

    public static KycQueueItem from(KycApplication kyc) {
        return new KycQueueItem(kyc.getId(), kyc.getUserId(), kyc.getCustomerName(), kyc.getCity(),
                kyc.isPep(), kyc.getCreatedAt());
    }
}