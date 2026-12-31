package com.digitalbank.transaction.dto;

import com.digitalbank.transaction.entity.BankTransaction;

/** repeated = this key was sent before, so this is the earlier transaction. */
public record StartedTransaction(BankTransaction transaction, boolean repeated) {
}