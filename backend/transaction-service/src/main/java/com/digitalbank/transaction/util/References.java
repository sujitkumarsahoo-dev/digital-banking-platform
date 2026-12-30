package com.digitalbank.transaction.util;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Makes references such as TXN20261230K7M2QX9RTB. */
public final class References {

    /** No 0/O or 1/I, so a customer can read a reference out loud without mistakes. */
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private References() {
    }

    public static String next(Clock clock) {
        StringBuilder reference = new StringBuilder("TXN")
                .append(LocalDate.now(clock).format(DateTimeFormatter.BASIC_ISO_DATE));
        for (int i = 0; i < 10; i++) {
            reference.append(LETTERS.charAt(RANDOM.nextInt(LETTERS.length())));
        }
        return reference.toString();
    }
}