package com.digitalbank.transaction.dto;

import com.digitalbank.transaction.entity.TransactionType;

import java.time.LocalDate;

/** What the customer chose on the history page. Anything left empty is null. */
public record HistoryFilter(String accountNumber, TransactionType type, LocalDate from, LocalDate to) {
}