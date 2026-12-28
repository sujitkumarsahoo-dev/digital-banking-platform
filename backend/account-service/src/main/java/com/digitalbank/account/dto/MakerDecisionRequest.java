package com.digitalbank.account.dto;

import com.digitalbank.account.entity.MakerDecision;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The comment is required for REQUEST_INFO (checked in the service). */
public record MakerDecisionRequest(@NotNull MakerDecision decision, @Size(max = 500) String comment) {}