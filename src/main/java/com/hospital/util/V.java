package com.hospital.util;

import java.math.BigDecimal;

/** Input validation helpers. All throw IllegalArgumentException with a user-friendly message. */
public final class V {
    private V() {}

    public static String required(String s, String field) {
        s = s == null ? "" : s.trim();
        if (s.isEmpty()) throw new IllegalArgumentException(field + " is required.");
        return max(s, 100, field);
    }

    public static String max(String s, int len, String field) {
        s = s == null ? "" : s.trim();
        if (s.length() > len) throw new IllegalArgumentException(field + " must be at most " + len + " characters.");
        return s;
    }

    public static String phone(String s) {
        s = s == null ? "" : s.trim();
        if (!s.isEmpty() && !s.matches("\\+?[0-9]{10,13}"))
            throw new IllegalArgumentException("Phone must be 10-13 digits (optional leading +).");
        return s;
    }

    public static String email(String s) {
        s = s == null ? "" : s.trim();
        if (!s.isEmpty() && !s.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$"))
            throw new IllegalArgumentException("Email address is not valid.");
        return max(s, 100, "Email");
    }

    public static BigDecimal money(String s, String field) {
        try {
            BigDecimal b = new BigDecimal(s == null ? "" : s.trim());
            if (b.signum() < 0 || b.compareTo(new BigDecimal("9999999")) > 0) throw new NumberFormatException();
            return b.setScale(2, java.math.RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a valid positive amount.");
        }
    }
}
