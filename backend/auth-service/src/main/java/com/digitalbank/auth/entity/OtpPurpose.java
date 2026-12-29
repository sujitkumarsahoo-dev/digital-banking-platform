package com.digitalbank.auth.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum OtpPurpose {

    REGISTER(false),
    LOGIN(false),
    UNLOCK(false),
    ADD_PAYEE(true),
    TRANSFER(true);

    /** true = approves an action of a logged-in customer, so only our own services may ask for it. */
    private final boolean approval;
}