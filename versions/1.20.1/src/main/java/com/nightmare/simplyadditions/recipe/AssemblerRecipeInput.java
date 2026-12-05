package com.nightmare.simplyadditions.recipe;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 3x3 {@link SimpleContainer} adapter for matching {@link AssemblerRecipe} in MC 1.20.1.
 */
public final class AssemblerRecipeInput extends SimpleContainer {
    public static final int WIDTH = 3;
    public static final int HEIGHT = 3;
    public static final int SLOT_COUNT = WIDTH * HEIGHT;

    public AssemblerRecipeInput(List<ItemStack> grid) {
        super(SLOT_COUNT);
        for (int i = 0; i < Math.min(SLOT_COUNT, grid.size()); i++) {
            setItem(i, grid.get(i));
        }
    }
}
