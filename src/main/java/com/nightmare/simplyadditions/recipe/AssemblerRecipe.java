package com.nightmare.simplyadditions.recipe;

import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.registry.ModRecipes;
import com.nightmare.simplyadditions.util.AssemblerTier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Custom NeoForge 1.21.1 shaped 3x3 recipe for Simply Assemblers ({@code simplyadditions:assembler}).
 * Uses {@link ShapedRecipePattern} plus {@code energyCost}, {@code processTime}, and {@code requiredTier} (1..3).
 */
public final class AssemblerRecipe implements Recipe<AssemblerRecipeInput> {
    private final ShapedRecipePattern pattern;
    private final ItemStack result;
    private final int energyCost;
    private final int processTime;
    private final int requiredTier;

    public AssemblerRecipe(
            ShapedRecipePattern pattern,
            ItemStack result,
            int energyCost,
            int processTime,
            int requiredTier
    ) {
        this.pattern = pattern;
        this.result = result;
        this.energyCost = Math.max(1, energyCost);
        this.processTime = Math.max(1, processTime);
        this.requiredTier = Math.max(1, Math.min(3, requiredTier));
    }

    public ShapedRecipePattern getPattern() {
        return pattern;
    }

    public ItemStack getResult() {
        return result;
    }

    public int getEnergyCost() {
        return energyCost;
    }

    public int getProcessTime() {
        return processTime;
    }

    public int getRequiredTier() {
        return requiredTier;
    }

    /**
     * Computes real processing duration in ticks for the given {@link AssemblerTier},
     * accounting for its speed multiplier while never exceeding its {@code maxConsumption} FE/t rating.
     */
    public int computeRealProcessTime(AssemblerTier tier) {
        int speedAdjusted = Math.max(1, (int) Math.ceil(processTime / tier.getSpeedMultiplier()));
        int powerBound = Math.max(1, (int) Math.ceil((double) energyCost / tier.getMaxConsumption()));
        return Math.max(speedAdjusted, powerBound);
    }

    /**
     * Consumes one item from every non-empty slot in the 3x3 grid ({@code 0..8}).
     * Because {@link ShapedRecipePattern#matches} guarantees exact ingredient count equality,
     * every occupied slot in {@code 0..8} corresponds to a matched pattern cell.
     */
    public void consumeInputs(ItemStackHandler handler) {
        for (int slot = 0; slot < AssemblerRecipeInput.SLOT_COUNT; slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                handler.extractItem(slot, 1, false);
            }
        }
    }

    @Override
    public boolean matches(AssemblerRecipeInput input, Level level) {
        return pattern.matches(input.asCraftingInput());
    }

    @Override
    public ItemStack assemble(AssemblerRecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= pattern.width() && height >= pattern.height();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return pattern.ingredients();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getToastSymbol() {
        return switch (requiredTier) {
            case 2 -> new ItemStack(ModBlocks.ADVANCED_ASSEMBLER.get());
            case 3 -> new ItemStack(ModBlocks.ULTIMATE_ASSEMBLER.get());
            default -> new ItemStack(ModBlocks.BASIC_ASSEMBLER.get());
        };
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ASSEMBLER_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ASSEMBLER_TYPE.get();
    }
}
