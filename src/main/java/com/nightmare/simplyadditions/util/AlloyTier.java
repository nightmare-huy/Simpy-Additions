package com.nightmare.simplyadditions.util;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.util.StringRepresentable;

/**
 * Defines the 3 endgame metallurgy tiers introduced in Part 2 of Simply Additions
 * for Energy Storage Cells and Supercharged Conduits.
 */
public enum AlloyTier implements StringRepresentable {
    FERRO_FLUX(
            "ferro_flux", 1, ChatFormatting.GOLD, 0xFFD97736,
            // Energy Cell: 10M FE, 50K FE/t
            10_000_000L, 50_000L,
            // Energy Conduit: 64,000 FE/t
            64_000L,
            // Item Conduit: 64 items every 10 ticks (0.5s)
            64, 10,
            // Fluid Conduit: 16,000 mB/t
            16_000,
            // Chemical Conduit: 16,000 mB/t
            16_000L
    ),
    VOID_GOLD(
            "void_gold", 2, ChatFormatting.LIGHT_PURPLE, 0xFFEAB308,
            // Energy Cell: 100M FE, 1M FE/t
            100_000_000L, 1_000_000L,
            // Energy Conduit: 1,024,000 FE/t (~1M FE/t)
            1_024_000L,
            // Item Conduit: 64 items EVERY tick (20 stacks/s)
            64, 1,
            // Fluid Conduit: 256,000 mB/t
            256_000,
            // Chemical Conduit: 256,000 mB/t
            256_000L
    ),
    SIMPLYRIUM(
            "simplyrium", 3, ChatFormatting.AQUA, 0xFF2DD4BF,
            // Energy Cell: 2,000,000,000 FE (2G FE), 20,000,000 FE/t
            2_000_000_000L, 20_000_000L,
            // Energy Conduit: Integer.MAX_VALUE / effectively infinite per tick
            Integer.MAX_VALUE,
            // Item Conduit: 1024 items (16 stacks) EVERY tick
            1024, 1,
            // Fluid Conduit: Integer.MAX_VALUE mB/t
            Integer.MAX_VALUE,
            // Chemical Conduit: Integer.MAX_VALUE mB/t
            Integer.MAX_VALUE
    );

    public static final Codec<AlloyTier> CODEC = StringRepresentable.fromEnum(AlloyTier::values);

    private final String id;
    private final int level;
    private final ChatFormatting chatColor;
    private final int badgeColor;
    private final long cellCapacity;
    private final long cellTransferRate;
    private final long energyConduitRate;
    private final int itemConduitBatch;
    private final int itemConduitInterval;
    private final int fluidConduitRate;
    private final long chemicalConduitRate;

    AlloyTier(
            String id, int level, ChatFormatting chatColor, int badgeColor,
            long cellCapacity, long cellTransferRate,
            long energyConduitRate,
            int itemConduitBatch, int itemConduitInterval,
            int fluidConduitRate,
            long chemicalConduitRate
    ) {
        this.id = id;
        this.level = level;
        this.chatColor = chatColor;
        this.badgeColor = badgeColor;
        this.cellCapacity = cellCapacity;
        this.cellTransferRate = cellTransferRate;
        this.energyConduitRate = energyConduitRate;
        this.itemConduitBatch = itemConduitBatch;
        this.itemConduitInterval = itemConduitInterval;
        this.fluidConduitRate = fluidConduitRate;
        this.chemicalConduitRate = chemicalConduitRate;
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

    public int getBadgeColor() {
        return badgeColor;
    }

    public long getCellCapacity() {
        return cellCapacity;
    }

    public long getCellTransferRate() {
        return cellTransferRate;
    }

    public long getEnergyConduitRate() {
        return energyConduitRate;
    }

    public int getItemConduitBatch() {
        return itemConduitBatch;
    }

    public int getItemConduitInterval() {
        return itemConduitInterval;
    }

    public int getFluidConduitRate() {
        return fluidConduitRate;
    }

    public long getChemicalConduitRate() {
        return chemicalConduitRate;
    }

    public boolean isInfiniteFlow() {
        return this == SIMPLYRIUM;
    }

    public MachineTier toDisplayTier() {
        return switch (this) {
            case FERRO_FLUX -> MachineTier.ADVANCED;
            case VOID_GOLD -> MachineTier.ULTIMATE;
            case SIMPLYRIUM -> MachineTier.ELITE;
        };
    }
}
