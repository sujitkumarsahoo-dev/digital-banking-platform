package com.digitalbank.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OverrideCheckRequest(@NotNull Boolean passed, @NotBlank @Size(max = 400) String reason) {}