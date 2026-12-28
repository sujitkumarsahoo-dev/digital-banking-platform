package com.digitalbank.account.dto;

import com.digitalbank.account.entity.FreezeReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The note is required when the reason is OTHER (checked in the service). */
public record FreezeRequest(@NotNull FreezeReason reason, @Size(max = 500) String note) {}