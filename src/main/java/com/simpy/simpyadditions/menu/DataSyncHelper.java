package com.simpy.simpyadditions.menu;

import net.minecraft.world.inventory.ContainerData;

/**
 * Splits and rejoins 32-bit integers across two 16-bit {@link ContainerData} slots.
 * Vanilla {@code ClientboundContainerSetDataPacket} truncates each slot to a signed {@code short},
 * so large FE buffers (up to 25,000,000 FE) must be split into low and high 16-bit halves.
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
}
