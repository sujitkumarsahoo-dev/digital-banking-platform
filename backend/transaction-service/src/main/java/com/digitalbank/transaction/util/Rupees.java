package com.digitalbank.transaction.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Writes amounts the Indian way: 200000 becomes ₹2,00,000. */
public final class Rupees {

    private Rupees() {
    }

    public static String format(BigDecimal amount) {
        String[] parts = amount.setScale(2, RoundingMode.HALF_UP).toPlainString().split("\\.");
        String whole = parts[0];
        int cut = Math.max(whole.length() - 3, 0);                                    // the last 3 digits stay together
        String front = whole.substring(0, cut).replaceAll("\\B(?=(\\d{2})+$)", ",");  // then a comma every 2 digits
        String paise = "00".equals(parts[1]) ? "" : "." + parts[1];
        return "₹" + (front.isEmpty() ? "" : front + ",") + whole.substring(cut) + paise;
    }
}