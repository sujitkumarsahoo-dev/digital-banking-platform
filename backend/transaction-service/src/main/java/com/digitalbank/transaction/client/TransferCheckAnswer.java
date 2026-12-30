package com.digitalbank.transaction.client;

/** trusted = own account, or a payee saved long enough ago. */
public record TransferCheckAnswer(String receiverName, boolean trusted) {
}