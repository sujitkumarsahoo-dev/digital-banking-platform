package com.digitalbank.account.event;

import com.digitalbank.account.entity.KycStatus;

/** infoNeeded is the maker's comment; empty for every status except INFO_REQUESTED. */
public record KycStatusChangedEvent(Long kycId, String customerName, String customerEmail,
                                    KycStatus status, String infoNeeded) {}