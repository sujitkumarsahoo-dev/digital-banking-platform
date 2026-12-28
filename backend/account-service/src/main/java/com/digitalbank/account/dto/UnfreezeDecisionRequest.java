package com.digitalbank.account.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The note is required when approved is false (checked in the service). */
public record UnfreezeDecisionRequest(@NotNull Boolean approved, @Size(max = 500) String note) {}