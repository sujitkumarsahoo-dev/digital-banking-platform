package com.digitalbank.account.entity;

/** Everything the admin audit log can record. The unfreeze ones are used in the next step. */
public enum AdminAction { ACCOUNT_FROZEN, UNFREEZE_REQUESTED, UNFREEZE_APPROVED, UNFREEZE_REJECTED }