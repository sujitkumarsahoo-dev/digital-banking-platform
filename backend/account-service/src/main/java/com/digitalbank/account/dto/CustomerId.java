package com.digitalbank.account.dto;

/** The number a customer sees and quotes. It never changes, however many applications they make. */
public final class CustomerId {

    private static final long FIRST_NUMBER = 10_000_000L;

    private CustomerId() {
    }

    /** User 9 becomes 10000009. */
    public static String of(Long userId) {
        return userId == null ? null : String.valueOf(FIRST_NUMBER + userId);
    }
}