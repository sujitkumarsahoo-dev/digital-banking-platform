package com.digitalbank.transaction.client;

/** trusted = own account, or a payee saved long enough ago. Both names are partly hidden. */
public record TransferCheckAnswer(String receiverName, boolean trusted, Long receiverUserId, String senderName) {
}