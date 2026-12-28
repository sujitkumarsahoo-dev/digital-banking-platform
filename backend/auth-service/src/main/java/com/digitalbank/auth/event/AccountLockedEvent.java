package com.digitalbank.auth.event;

import java.time.LocalDateTime;

public record AccountLockedEvent(String email, LocalDateTime lockedUntil) {}