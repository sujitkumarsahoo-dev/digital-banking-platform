package com.digitalbank.account.dto;

/** trusted = own account, or a payee saved long enough ago. Otherwise only the small daily limit applies. */
public record TransferCheckResult(String receiverName, boolean trusted) {
}