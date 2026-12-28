package com.digitalbank.account.dto;

import com.digitalbank.account.entity.CheckerDecision;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The comment is required for REJECT and REFER_BACK (checked in the service). */
public record CheckerDecisionRequest(@NotNull CheckerDecision decision, @Size(max = 500) String comment) {}