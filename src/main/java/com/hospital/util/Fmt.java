package com.hospital.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Formats database values for display in tables. */
public final class Fmt {
    private Fmt() {}

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    public static Object cell(Object o) {
        if (o == null) return "";
        if (o instanceof java.sql.Timestamp t) return t.toLocalDateTime().format(DT);
        if (o instanceof LocalDateTime t) return t.format(DT);
        if (o instanceof java.sql.Time t) return t.toLocalTime().format(HM);
        if (o instanceof BigDecimal b) return b.setScale(2, RoundingMode.HALF_UP).toPlainString();
        return o;
    }

    public static String money(Object o) {
        BigDecimal b = o instanceof BigDecimal bd ? bd : new BigDecimal(String.valueOf(o == null ? 0 : o));
        return "\u20B9" + String.format("%,.2f", b);
    }

    public static String str(Object o) { return o == null ? "" : String.valueOf(o); }

    public static int num(Object o) { return ((Number) o).intValue(); }
}
