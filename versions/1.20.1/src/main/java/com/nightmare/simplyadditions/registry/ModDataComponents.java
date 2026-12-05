package com.nightmare.simplyadditions.registry;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * ItemStack NBT persistence keys for Minecraft 1.20.1 (replaces 1.21.1 {@code DataComponents}
 * so Energy Storage Cells retain their 64-bit FE charge and 6-side I/O mask identically).
 */
public final class ModDataComponents {
    public static final String TAG_STORED_ENERGY = "StoredEnergy";
    public static final String TAG_SIDE_CONFIG = "SideConfig";

    private ModDataComponents() {
    }

    public static long getStoredEnergy(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_STORED_ENERGY, Tag.TAG_ANY_NUMERIC)) {
            return Math.max(0L, tag.getLong(TAG_STORED_ENERGY));
        }
        return 0L;
    }

    public static void setStoredEnergy(ItemStack stack, long energy) {
        if (energy > 0L) {
            stack.getOrCreateTag().putLong(TAG_STORED_ENERGY, energy);
        } else if (stack.hasTag()) {
            CompoundTag tag = stack.getTag();
            if (tag != null) {
                tag.remove(TAG_STORED_ENERGY);
                if (tag.isEmpty()) {
                    stack.setTag(null);
                }
            }
        }
    }

    @Nullable
    public static Integer getSideConfig(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_SIDE_CONFIG, Tag.TAG_ANY_NUMERIC)) {
            return tag.getInt(TAG_SIDE_CONFIG);
        }
        return null;
    }

    public static void setSideConfig(ItemStack stack, int packedMask) {
        stack.getOrCreateTag().putInt(TAG_SIDE_CONFIG, packedMask);
    }
}
