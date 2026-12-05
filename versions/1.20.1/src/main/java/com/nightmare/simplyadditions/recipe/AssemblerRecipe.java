package com.nightmare.simplyadditions.recipe;

import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.registry.ModRecipes;
import com.nightmare.simplyadditions.util.AssemblerTier;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Custom Forge 1.20.1 shaped 3x3 recipe for Simply Assemblers ({@code simplyadditions:assembler}).
 */
public final class AssemblerRecipe implements Recipe<AssemblerRecipeInput> {
    private final ResourceLocation id;
    private final int width;
    private final int height;
    private final NonNullList<Ingredient> recipeItems;
    private final ItemStack result;
    private final int energyCost;
    private final int processTime;
    private final int requiredTier;

    public AssemblerRecipe(
            ResourceLocation id,
            int width,
            int height,
            NonNullList<Ingredient> recipeItems,
            ItemStack result,
            int energyCost,
            int processTime,
            int requiredTier
    ) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.recipeItems = recipeItems;
        this.result = result;
        this.energyCost = Math.max(1, energyCost);
        this.processTime = Math.max(1, processTime);
        this.requiredTier = Math.max(1, Math.min(3, requiredTier));
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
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

    public int computeRealProcessTime(AssemblerTier tier) {
        int speedAdjusted = Math.max(1, (int) Math.ceil(processTime / tier.getSpeedMultiplier()));
        int powerBound = Math.max(1, (int) Math.ceil((double) energyCost / tier.getMaxConsumption()));
        return Math.max(speedAdjusted, powerBound);
    }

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
        for (int ox = 0; ox <= AssemblerRecipeInput.WIDTH - width; ox++) {
            for (int oy = 0; oy <= AssemblerRecipeInput.HEIGHT - height; oy++) {
                if (matchesAt(input, ox, oy, true) || matchesAt(input, ox, oy, false)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean matchesAt(AssemblerRecipeInput input, int offsetX, int offsetY, boolean mirrored) {
        for (int gx = 0; gx < AssemblerRecipeInput.WIDTH; gx++) {
            for (int gy = 0; gy < AssemblerRecipeInput.HEIGHT; gy++) {
                int px = gx - offsetX;
                int py = gy - offsetY;
                Ingredient expected = Ingredient.EMPTY;
                if (px >= 0 && py >= 0 && px < width && py < height) {
                    int idx = mirrored ? (width - px - 1 + py * width) : (px + py * width);
                    expected = recipeItems.get(idx);
                }
                if (!expected.test(input.getItem(gx + gy * AssemblerRecipeInput.WIDTH))) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(AssemblerRecipeInput input, RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int w, int h) {
        return w >= width && h >= height;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return recipeItems;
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
