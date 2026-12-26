package com.digitalbank.account.entity;

/** Everything the audit log can record. The later ones are used in the next steps. */
public enum KycAuditAction {
    SENT_TO_CHECKER, INFO_REQUESTED, RESUBMITTED, CHECK_OVERRIDDEN, REFERRED_BACK, APPROVED, REJECTED
}