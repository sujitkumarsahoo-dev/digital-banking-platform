package com.digitalbank.account.util;

import java.util.Arrays;
import java.util.stream.Collectors;

/** "Amit Patel" becomes "A*** P****": enough to spot a wrong account, without giving away the name. */
public final class NameMask {

    private NameMask() {
    }

    public static String mask(String fullName) {
        return Arrays.stream(fullName.trim().split("\\s+"))
                .map(word -> word.charAt(0) + "*".repeat(word.length() - 1))
                .collect(Collectors.joining(" "));
    }
}