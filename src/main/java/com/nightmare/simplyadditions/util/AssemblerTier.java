package com.nightmare.simplyadditions.util;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.util.StringRepresentable;

/**
 * Defines the three progression tiers of Simply Assemblers (FE-powered 3x3 crafting machines).
 */
public enum AssemblerTier implements StringRepresentable {
    BASIC(1, "basic_assembler", "T1", 1_000_000, 500, 20_000, 1.0, 0xFFD98B5F, ChatFormatting.GOLD),
    ADVANCED(2, "advanced_assembler", "T2", 10_000_000, 5_000, 200_000, 2.5, 0xFFE6C245, ChatFormatting.YELLOW),
    ULTIMATE(3, "ultimate_assembler", "T3", 100_000_000, 50_000, 2_000_000, 6.0, 0xFF56C9C2, ChatFormatting.AQUA);

    public static final Codec<AssemblerTier> CODEC = StringRepresentable.fromEnum(AssemblerTier::values);

    private final int level;
    private final String registryName;
    private final String badgeText;
    private final int energyCapacity;
    private final int maxConsumption;
    private final int maxReceive;
    private final double speedMultiplier;
    private final int accentColor;
    private final ChatFormatting chatColor;

    AssemblerTier(
            int level,
            String registryName,
            String badgeText,
            int energyCapacity,
            int maxConsumption,
            int maxReceive,
            double speedMultiplier,
            int accentColor,
            ChatFormatting chatColor
    ) {
        this.level = level;
        this.registryName = registryName;
        this.badgeText = badgeText;
        this.energyCapacity = energyCapacity;
        this.maxConsumption = maxConsumption;
        this.maxReceive = maxReceive;
        this.speedMultiplier = speedMultiplier;
        this.accentColor = accentColor;
        this.chatColor = chatColor;
    }

    public int getLevel() {
        return level;
    }

    public String getRegistryName() {
        return registryName;
    }

    public String getBadgeText() {
        return badgeText;
    }

    public int getEnergyCapacity() {
        return energyCapacity;
    }

    public int getMaxConsumption() {
        return maxConsumption;
    }

    public int getMaxReceive() {
        return maxReceive;
    }

    public double getSpeedMultiplier() {
        return speedMultiplier;
    }

    public String getFormattedSpeed() {
        return String.format(java.util.Locale.ROOT, "%.1fx", speedMultiplier);
    }

    public int getAccentColor() {
        return accentColor;
    }

    public ChatFormatting getChatColor() {
        return chatColor;
    }

    @Override
    public String getSerializedName() {
        return registryName;
    }

    public static AssemblerTier byLevel(int level) {
        return switch (level) {
            case 2 -> ADVANCED;
            case 3 -> ULTIMATE;
            default -> BASIC;
        };
    }
}
