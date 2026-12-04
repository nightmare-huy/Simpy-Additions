package com.nightmare.simplyadditions.util;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Common-safe client-side position tracker for Growth Accelerators with 3D area visualization enabled.
 * Kept free of client-only imports so {@code GrowthAcceleratorBlockEntity} can safely update it
 * without loading client rendering classes on a dedicated server.
 */
public final class AreaPreviewTracker {
    private static final Map<ResourceKey<Level>, Set<BlockPos>> TRACKED = new ConcurrentHashMap<>();

    private AreaPreviewTracker() {
    }

    public static void setTracked(Level level, BlockPos pos, boolean enabled) {
        if (level == null || !level.isClientSide) {
            return;
        }
        ResourceKey<Level> dimension = level.dimension();
        if (enabled) {
            TRACKED.computeIfAbsent(dimension, key -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
        } else {
            Set<BlockPos> positions = TRACKED.get(dimension);
            if (positions != null) {
                positions.remove(pos);
                if (positions.isEmpty()) {
                    TRACKED.remove(dimension, positions);
                }
            }
        }
    }

    public static Set<BlockPos> getTracked(ResourceKey<Level> dimension) {
        Set<BlockPos> positions = TRACKED.get(dimension);
        return positions != null ? positions : Collections.emptySet();
    }

    public static void clearDimension(ResourceKey<Level> dimension) {
        TRACKED.remove(dimension);
    }

    public static void clearAll() {
        TRACKED.clear();
    }
}
