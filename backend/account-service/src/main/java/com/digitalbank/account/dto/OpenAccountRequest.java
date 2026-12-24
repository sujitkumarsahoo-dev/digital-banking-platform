package com.digitalbank.account.dto;

import com.digitalbank.account.entity.AccountType;
import jakarta.validation.constraints.NotNull;

public record OpenAccountRequest(@NotNull AccountType type) {}