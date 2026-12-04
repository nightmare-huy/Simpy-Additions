package com.nightmare.simplyadditions.util;

import net.minecraft.network.chat.Component;

/**
 * Redstone operating modes for controllable machines.
 */
public enum RedstoneMode {
    ALWAYS_ACTIVE("always_active"),
    HIGH_SIGNAL("high_signal"),
    LOW_SIGNAL("low_signal");

    private static final RedstoneMode[] VALUES = values();
    private final String translationSuffix;

    RedstoneMode(String translationSuffix) {
        this.translationSuffix = translationSuffix;
    }

    public boolean canOperate(boolean hasRedstoneSignal) {
        return switch (this) {
            case ALWAYS_ACTIVE -> true;
            case HIGH_SIGNAL -> hasRedstoneSignal;
            case LOW_SIGNAL -> !hasRedstoneSignal;
        };
    }

    public RedstoneMode next() {
        return VALUES[(this.ordinal() + 1) % VALUES.length];
    }

    public static RedstoneMode byOrdinal(int ordinal) {
        if (ordinal < 0 || ordinal >= VALUES.length) {
            return ALWAYS_ACTIVE;
        }
        return VALUES[ordinal];
    }

    public Component getDisplayName() {
        return Component.translatable("gui.simplyadditions.redstone." + translationSuffix);
    }
}
