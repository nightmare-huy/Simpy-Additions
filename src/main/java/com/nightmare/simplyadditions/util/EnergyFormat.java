package com.nightmare.simplyadditions.util;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Utility for human-readable FE / mB formatting (both {@code int} and {@code long}) in tooltips and GUIs.
 */
public final class EnergyFormat {
    private static final NumberFormat INTEGER_FORMAT = NumberFormat.getIntegerInstance(Locale.US);

    private EnergyFormat() {
    }

    public static String exact(int value) {
        return exact((long) value);
    }

    public static String exact(long value) {
        synchronized (INTEGER_FORMAT) {
            return INTEGER_FORMAT.format(value);
        }
    }

    public static String compact(int value) {
        return compact((long) value);
    }

    public static String compact(long value) {
        if (value >= 1_000_000_000L) {
            return String.format(Locale.US, "%.2fG", value / 1_000_000_000.0);
        }
        if (value >= 1_000_000L) {
            return String.format(Locale.US, "%.2fM", value / 1_000_000.0);
        }
        if (value >= 10_000L) {
            return String.format(Locale.US, "%.1fK", value / 1_000.0);
        }
        return exact(value);
    }

    public static String rateOrInfinite(long value, String unit) {
        if (value >= Integer.MAX_VALUE) {
            return "∞ (" + exact(value) + " " + unit + ")";
        }
        return exact(value) + " " + unit;
    }
}
