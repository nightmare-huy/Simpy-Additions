package com.simpy.simpyadditions.util;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Utility for human-readable FE formatting in tooltips and GUIs.
 */
public final class EnergyFormat {
    private static final NumberFormat INTEGER_FORMAT = NumberFormat.getIntegerInstance(Locale.US);

    private EnergyFormat() {
    }

    public static String exact(int value) {
        synchronized (INTEGER_FORMAT) {
            return INTEGER_FORMAT.format(value);
        }
    }

    public static String compact(int value) {
        if (value >= 1_000_000) {
            return String.format(Locale.US, "%.2fM", value / 1_000_000.0);
        }
        if (value >= 10_000) {
            return String.format(Locale.US, "%.1fK", value / 1_000.0);
        }
        return exact(value);
    }
}
