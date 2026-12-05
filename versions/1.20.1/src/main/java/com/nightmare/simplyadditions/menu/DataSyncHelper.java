package com.nightmare.simplyadditions.menu;

import net.minecraft.world.inventory.ContainerData;

/**
 * Splits and rejoins 32-bit {@code int} (2 slots) and 64-bit {@code long} (4 slots) across
 * 16-bit {@link ContainerData} entries. Vanilla {@code ClientboundContainerSetDataPacket}
 * truncates each slot to a signed {@code short}, so large FE buffers (up to 2,000,000,000+ FE)
 * must be split into 16-bit chunks to prevent overflow or sign-extension corruption.
 */
public final class DataSyncHelper {
    private DataSyncHelper() {
    }

    public static int lowBits(int value) {
        return value & 0xFFFF;
    }

    public static int highBits(int value) {
        return (value >>> 16) & 0xFFFF;
    }

    public static int join(int low, int high) {
        return ((high & 0xFFFF) << 16) | (low & 0xFFFF);
    }

    public static int getInt(ContainerData data, int lowIndex, int highIndex) {
        return join(data.get(lowIndex), data.get(highIndex));
    }

    public static void setInt(ContainerData data, int lowIndex, int highIndex, int value) {
        data.set(lowIndex, lowBits(value));
        data.set(highIndex, highBits(value));
    }

    public static int longWord(long value, int wordIndex) {
        return (int) ((value >>> (wordIndex * 16)) & 0xFFFFL);
    }

    public static long setLongWord(long current, int wordIndex, int shortVal) {
        long shift = wordIndex * 16L;
        long mask = 0xFFFFL << shift;
        return (current & ~mask) | ((shortVal & 0xFFFFL) << shift);
    }

    public static long getLong(ContainerData data, int baseIndex) {
        long w0 = data.get(baseIndex) & 0xFFFFL;
        long w1 = data.get(baseIndex + 1) & 0xFFFFL;
        long w2 = data.get(baseIndex + 2) & 0xFFFFL;
        long w3 = data.get(baseIndex + 3) & 0xFFFFL;
        return w0 | (w1 << 16) | (w2 << 32) | (w3 << 48);
    }

    public static void setLong(ContainerData data, int baseIndex, long value) {
        data.set(baseIndex, longWord(value, 0));
        data.set(baseIndex + 1, longWord(value, 1));
        data.set(baseIndex + 2, longWord(value, 2));
        data.set(baseIndex + 3, longWord(value, 3));
    }
}
