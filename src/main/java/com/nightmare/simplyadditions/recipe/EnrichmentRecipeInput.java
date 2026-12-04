package com.nightmare.simplyadditions.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.List;

/**
 * {@link RecipeInput} wrapper holding the 4 input slots of the Enrichment Chamber.
 */
public record EnrichmentRecipeInput(List<ItemStack> inputs) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        if (index < 0 || index >= inputs.size()) {
            return ItemStack.EMPTY;
        }
        return inputs.get(index);
    }

    @Override
    public int size() {
        return inputs.size();
    }
}
