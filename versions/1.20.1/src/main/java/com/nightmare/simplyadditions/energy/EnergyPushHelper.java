package com.nightmare.simplyadditions.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;

/**
 * Helper utility that pushes FE out of a generator's {@link ModEnergyStorage} into adjacent
 * capability-aware blocks and cables along the allowed {@link Direction}s.
 */
public final class EnergyPushHelper {
    public static final Direction[] ALL_SIDES = Direction.values();
    public static final Direction[] SOLAR_OUTPUT_SIDES = {
            Direction.DOWN,
            Direction.NORTH,
            Direction.SOUTH,
            Direction.EAST,
            Direction.WEST
    };

    private EnergyPushHelper() {
    }

    public static void pushEnergy(Level level, BlockPos pos, ModEnergyStorage source, Direction[] outputSides) {
        if (level.isClientSide || source.getEnergyStored() <= 0) {
            return;
        }

        int maxPerTick = Math.min(source.getEnergyStored(), source.getMaxExtractRate());
        if (maxPerTick <= 0) {
            return;
        }

        IEnergyStorage[] targets = new IEnergyStorage[outputSides.length];
        int targetCount = 0;

        for (Direction direction : outputSides) {
            BlockPos neighborPos = pos.relative(direction);
            if (!level.isLoaded(neighborPos)) {
                continue;
            }
            BlockEntity neighborBe = level.getBlockEntity(neighborPos);
            if (neighborBe == null) {
                continue;
            }
            IEnergyStorage receiver = neighborBe.getCapability(ForgeCapabilities.ENERGY, direction.getOpposite()).orElse(null);
            if (receiver != null && receiver.canReceive()) {
                targets[targetCount++] = receiver;
            }
        }

        if (targetCount == 0) {
            return;
        }

        int remaining = maxPerTick;
        for (int i = 0; i < targetCount && remaining > 0; i++) {
            IEnergyStorage receiver = targets[i];
            int share = Math.max(1, remaining / (targetCount - i));
            int simulated = source.extractEnergy(Math.min(share, remaining), true);
            if (simulated <= 0) {
                continue;
            }
            int accepted = receiver.receiveEnergy(simulated, false);
            if (accepted > 0) {
                source.extractEnergy(accepted, false);
                remaining -= accepted;
            }
        }
    }
}
