package com.nightmare.simplyadditions.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.ArrayList;
import java.util.List;

/**
 * 3x3 shaped {@link RecipeInput} wrapper for {@link AssemblerRecipe}.
 * Delegates trimming and ingredient counting to vanilla {@link CraftingInput#ofPositioned(int, int, List)}
 * so {@link net.minecraft.world.item.crafting.ShapedRecipePattern} matching handles shifted and mirrored shapes.
 */
public final class AssemblerRecipeInput implements RecipeInput {
    public static final int GRID_SIZE = 3;
    public static final int SLOT_COUNT = GRID_SIZE * GRID_SIZE;

    private final List<ItemStack> items;
    private final CraftingInput positionedInput;

    public AssemblerRecipeInput(List<ItemStack> gridItems) {
        List<ItemStack> normalized = new ArrayList<>(SLOT_COUNT);
        for (int i = 0; i < SLOT_COUNT; i++) {
            normalized.add(i < gridItems.size() ? gridItems.get(i) : ItemStack.EMPTY);
        }
        this.items = List.copyOf(normalized);
        this.positionedInput = CraftingInput.ofPositioned(GRID_SIZE, GRID_SIZE, this.items).input();
    }

    public CraftingInput asCraftingInput() {
        return positionedInput;
    }

    @Override
    public ItemStack getItem(int index) {
        return items.get(index);
    }

    @Override
    public int size() {
        return SLOT_COUNT;
    }

    @Override
    public boolean isEmpty() {
        return positionedInput.isEmpty();
    }
}
