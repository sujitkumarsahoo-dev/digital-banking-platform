package com.digitalbank.transaction.util;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

public final class BankDay {

    private BankDay() {
    }

    /** Midnight today in the clock's time zone, which is India for the bank. */
    public static Instant start(Clock clock) {
        return LocalDate.now(clock).atStartOfDay(clock.getZone()).toInstant();
    }
}