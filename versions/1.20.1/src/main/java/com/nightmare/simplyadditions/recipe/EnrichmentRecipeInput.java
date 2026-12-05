package com.nightmare.simplyadditions.recipe;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Lightweight 4-slot {@link SimpleContainer} adapter for matching {@link EnrichmentRecipe} in MC 1.20.1.
 */
public final class EnrichmentRecipeInput extends SimpleContainer {
    public EnrichmentRecipeInput(List<ItemStack> stacks) {
        super(stacks.size());
        for (int i = 0; i < stacks.size(); i++) {
            setItem(i, stacks.get(i));
        }
    }

    public int size() {
        return getContainerSize();
    }
}
