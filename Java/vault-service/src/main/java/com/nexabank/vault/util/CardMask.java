package com.nexabank.vault.util;

public final class CardMask {
    private CardMask() {
    }

    /** 4111111111111111 -> 4111********1111 (safe to show and to log). */
    public static String mask(String number) {
        if (number == null || number.length() < 8) {
            return "****";
        }
        return number.substring(0, 4) + "*".repeat(number.length() - 8) + number.substring(number.length() - 4);
    }
}
