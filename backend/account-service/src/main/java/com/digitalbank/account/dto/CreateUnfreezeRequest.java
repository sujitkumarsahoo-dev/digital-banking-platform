package com.digitalbank.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUnfreezeRequest(@NotBlank @Size(max = 500) String reason) {}