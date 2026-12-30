package com.digitalbank.account.dto;

/**
 * For transaction-service only: the user id must never go to a customer.
 * trusted = own account, or a payee saved long enough ago. Otherwise only the small daily limit applies.
 */
public record TransferCheckResult(
        String receiverName,         // partly hidden
        boolean trusted,
        Long receiverUserId,         // so the receiver can see the transfer in their history
        String senderName            // partly hidden, shown to the receiver
) {
}