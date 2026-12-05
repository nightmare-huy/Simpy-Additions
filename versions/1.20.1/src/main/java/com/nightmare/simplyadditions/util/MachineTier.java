package com.nightmare.simplyadditions.util;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.util.StringRepresentable;

/**
 * Defines all 5 technology tiers of Simply Additions machines along with their balanced stats.
 */
public enum MachineTier implements StringRepresentable {
    BASIC(
            "basic", 1, ChatFormatting.GREEN, 0xFF4ADE80,
            // Growth Accelerator: radius 1 (3x3), Y: -1..+2 (4h), 80t, 40 FE/t, 50,000 FE, geodes: 1 step/cycle (5 attempts)
            1, -1, 2, 80, 40, 50_000, 1, 5,
            // Coal Generator (x5): 200 FE/t, 200,000 FE, 1.0x
            200, 200_000, 1.0f,
            // Solar Panel (x5): 100 FE/t, 100,000 FE
            100, 100_000
    ),
    ADVANCED(
            "advanced", 2, ChatFormatting.GOLD, 0xFFFACC15,
            // Growth Accelerator: radius 2 (5x5), Y: -2..+3 (6h), 50t, 160 FE/t, 250,000 FE, geodes: 1 step/cycle (6 attempts)
            2, -2, 3, 50, 160, 250_000, 1, 6,
            // Coal Generator (x5): 800 FE/t, 800,000 FE, 1.2x
            800, 800_000, 1.2f,
            // Solar Panel (x5): 400 FE/t, 500,000 FE
            400, 500_000
    ),
    ELITE(
            "elite", 3, ChatFormatting.AQUA, 0xFF38BDF8,
            // Growth Accelerator: radius 3 (7x7), Y: -3..+4 (8h), 30t, 640 FE/t, 1,000,000 FE, geodes: 2 steps/cycle (6 attempts)
            3, -3, 4, 30, 640, 1_000_000, 2, 6,
            // Coal Generator (x5): 3,200 FE/t, 3,200,000 FE, 1.5x
            3_200, 3_200_000, 1.5f,
            // Solar Panel (x5): 1,600 FE/t, 2,500,000 FE
            1_600, 2_500_000
    ),
    ULTIMATE(
            "ultimate", 4, ChatFormatting.LIGHT_PURPLE, 0xFFC084FC,
            // Growth Accelerator: radius 5 (11x11), Y: -4..+6 (11h), 15t, 2,560 FE/t, 5,000,000 FE, geodes: 3 steps/cycle (8 attempts)
            5, -4, 6, 15, 2_560, 5_000_000, 3, 8,
            // Coal Generator (x6): 15,360 FE/t, 15,000,000 FE, 2.0x
            15_360, 15_000_000, 2.0f,
            // Solar Panel (x6): 7,680 FE/t, 12,000,000 FE
            7_680, 12_000_000
    ),
    SUPREME(
            "supreme", 5, ChatFormatting.RED, 0xFFFF5E7E,
            // Growth Accelerator: radius 7 (15x15), Y: -6..+8 (15h cube!), 5t, 10,240 FE/t, 25,000,000 FE, geodes: 6 steps/cycle (10 attempts)
            7, -6, 8, 5, 10_240, 25_000_000, 6, 10,
            // Coal Generator (x10): 102,400 FE/t, 100,000,000 FE, 3.0x
            102_400, 100_000_000, 3.0f,
            // Solar Panel (x10): 51,200 FE/t, 100,000,000 FE
            51_200, 100_000_000
    );

    public static final Codec<MachineTier> CODEC = StringRepresentable.fromEnum(MachineTier::values);

    private final String id;
    private final int level;
    private final ChatFormatting chatColor;
    private final int accentColor;

    // Growth Accelerator stats
    private final int acceleratorMaxRadius;
    private final int acceleratorMinY;
    private final int acceleratorMaxY;
    private final int acceleratorInterval;
    private final int acceleratorBaseCost;
    private final int acceleratorCapacity;
    private final int acceleratorGeodeSteps;
    private final int acceleratorGeodeAttemptsPerStep;

    // Coal Generator stats
    private final int coalFePerTick;
    private final int coalCapacity;
    private final float coalEfficiency;

    // Solar Panel stats
    private final int solarFePerTick;
    private final int solarCapacity;

    MachineTier(
            String id, int level, ChatFormatting chatColor, int accentColor,
            int acceleratorMaxRadius, int acceleratorMinY, int acceleratorMaxY,
            int acceleratorInterval, int acceleratorBaseCost, int acceleratorCapacity,
            int acceleratorGeodeSteps, int acceleratorGeodeAttemptsPerStep,
            int coalFePerTick, int coalCapacity, float coalEfficiency,
            int solarFePerTick, int solarCapacity
    ) {
        this.id = id;
        this.level = level;
        this.chatColor = chatColor;
        this.accentColor = accentColor;
        this.acceleratorMaxRadius = acceleratorMaxRadius;
        this.acceleratorMinY = acceleratorMinY;
        this.acceleratorMaxY = acceleratorMaxY;
        this.acceleratorInterval = acceleratorInterval;
        this.acceleratorBaseCost = acceleratorBaseCost;
        this.acceleratorCapacity = acceleratorCapacity;
        this.acceleratorGeodeSteps = acceleratorGeodeSteps;
        this.acceleratorGeodeAttemptsPerStep = acceleratorGeodeAttemptsPerStep;
        this.coalFePerTick = coalFePerTick;
        this.coalCapacity = coalCapacity;
        this.coalEfficiency = coalEfficiency;
        this.solarFePerTick = solarFePerTick;
        this.solarCapacity = solarCapacity;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String getId() {
        return id;
    }

    public int getLevel() {
        return level;
    }

    public ChatFormatting getChatColor() {
        return chatColor;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public float getRed() {
        return ((accentColor >> 16) & 0xFF) / 255.0f;
    }

    public float getGreen() {
        return ((accentColor >> 8) & 0xFF) / 255.0f;
    }

    public float getBlue() {
        return (accentColor & 0xFF) / 255.0f;
    }

    // --- Growth Accelerator ---
    public int getAcceleratorMaxRadius() {
        return acceleratorMaxRadius;
    }

    public int getAcceleratorMinY() {
        return acceleratorMinY;
    }

    public int getAcceleratorMaxY() {
        return acceleratorMaxY;
    }

    public int getAcceleratorHeight() {
        return acceleratorMaxY - acceleratorMinY + 1;
    }

    public int getAcceleratorGeodeSteps() {
        return acceleratorGeodeSteps;
    }

    public int getAcceleratorGeodeAttemptsPerStep() {
        return acceleratorGeodeAttemptsPerStep;
    }

    public int getAcceleratorInterval() {
        return acceleratorInterval;
    }

    public int getAcceleratorBaseCost() {
        return acceleratorBaseCost;
    }

    public int getAcceleratorCapacity() {
        return acceleratorCapacity;
    }

    public int getAcceleratorMaxReceive() {
        return Math.max(acceleratorBaseCost * 8, acceleratorCapacity / 20);
    }

    /**
     * Dynamic energy consumption scaled linearly by selected radius:
     * {@code BaseCost * (CurrentRadius / MaxRadius)}.
     */
    public int getAcceleratorCostForRadius(int currentRadius) {
        int clamped = Math.max(1, Math.min(currentRadius, acceleratorMaxRadius));
        return Math.max(1, Math.round(acceleratorBaseCost * ((float) clamped / acceleratorMaxRadius)));
    }

    // --- Coal Generator ---
    public int getCoalFePerTick() {
        return coalFePerTick;
    }

    public int getCoalCapacity() {
        return coalCapacity;
    }

    public float getCoalEfficiency() {
        return coalEfficiency;
    }

    public int getCoalMaxExtract() {
        return Math.max(coalFePerTick * 4, coalCapacity / 20);
    }

    // --- Solar Panel ---
    public int getSolarFePerTick() {
        return solarFePerTick;
    }

    public int getSolarCapacity() {
        return solarCapacity;
    }

    public int getSolarMaxExtract() {
        return Math.max(solarFePerTick * 4, solarCapacity / 20);
    }
}
