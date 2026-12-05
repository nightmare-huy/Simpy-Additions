package com.nightmare.simplyadditions.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.registry.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom Forge 1.20.1 {@link Recipe} for the Enrichment Chamber ({@code simplyadditions:enrichment}).
 * Supports 1 to 4 order-independent counted ingredients ({@link CountedIngredient}).
 */
public record EnrichmentRecipe(
        ResourceLocation id,
        List<CountedIngredient> ingredients,
        ItemStack result,
        int energyPerTick,
        int processTime
) implements Recipe<EnrichmentRecipeInput> {
    public static final int DEFAULT_ENERGY_PER_TICK = 200;
    public static final int DEFAULT_PROCESS_TIME = 60;

    public record CountedIngredient(Ingredient ingredient, int count) {
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean matches(EnrichmentRecipeInput input, Level level) {
        if (ingredients.isEmpty()) {
            return false;
        }
        int slotCount = input.size();
        int[] available = new int[slotCount];
        for (int i = 0; i < slotCount; i++) {
            ItemStack s = input.getItem(i);
            available[i] = s.isEmpty() ? 0 : s.getCount();
        }
        return matchBacktrack(input, available, 0);
    }

    private boolean matchBacktrack(EnrichmentRecipeInput input, int[] available, int reqIndex) {
        if (reqIndex >= ingredients.size()) {
            return true;
        }
        CountedIngredient req = ingredients.get(reqIndex);
        for (int slot = 0; slot < available.length; slot++) {
            if (available[slot] >= req.count() && req.ingredient().test(input.getItem(slot))) {
                available[slot] -= req.count();
                if (matchBacktrack(input, available, reqIndex + 1)) {
                    return true;
                }
                available[slot] += req.count();
            }
        }
        return false;
    }

    public boolean consumeInputs(ItemStackHandler handler, int inputSlotCount) {
        List<ItemStack> snapshot = new ArrayList<>(inputSlotCount);
        int[] available = new int[inputSlotCount];
        int[] chosenSlot = new int[ingredients.size()];
        for (int i = 0; i < inputSlotCount; i++) {
            ItemStack s = handler.getStackInSlot(i);
            snapshot.add(s);
            available[i] = s.isEmpty() ? 0 : s.getCount();
        }
        if (!findAssignment(snapshot, available, chosenSlot, 0)) {
            return false;
        }
        for (int reqIdx = 0; reqIdx < ingredients.size(); reqIdx++) {
            int slot = chosenSlot[reqIdx];
            int count = ingredients.get(reqIdx).count();
            handler.extractItem(slot, count, false);
        }
        return true;
    }

    private boolean findAssignment(List<ItemStack> stacks, int[] available, int[] chosenSlot, int reqIndex) {
        if (reqIndex >= ingredients.size()) {
            return true;
        }
        CountedIngredient req = ingredients.get(reqIndex);
        for (int slot = 0; slot < available.length; slot++) {
            if (available[slot] >= req.count() && req.ingredient().test(stacks.get(slot))) {
                available[slot] -= req.count();
                chosenSlot[reqIndex] = slot;
                if (findAssignment(stacks, available, chosenSlot, reqIndex + 1)) {
                    return true;
                }
                available[slot] += req.count();
            }
        }
        return false;
    }

    @Override
    public ItemStack assemble(EnrichmentRecipeInput input, RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (CountedIngredient ci : ingredients) {
            list.add(ci.ingredient());
        }
        return list;
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(ModBlocks.ENRICHMENT_CHAMBER.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ENRICHMENT_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ENRICHMENT_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<EnrichmentRecipe> {
        @Override
        public EnrichmentRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
            JsonArray arr = GsonHelper.getAsJsonArray(json, "ingredients");
            if (arr.isEmpty() || arr.size() > 4) {
                throw new JsonSyntaxException("Enrichment recipe must have 1 to 4 ingredients: " + recipeId);
            }
            List<CountedIngredient> list = new ArrayList<>(arr.size());
            for (JsonElement el : arr) {
                JsonObject obj = GsonHelper.convertToJsonObject(el, "ingredient entry");
                Ingredient ing = Ingredient.fromJson(obj.get("ingredient"));
                if (ing.isEmpty()) {
                    throw new JsonSyntaxException("Empty ingredient in enrichment recipe: " + recipeId);
                }
                int count = Math.max(1, GsonHelper.getAsInt(obj, "count", 1));
                list.add(new CountedIngredient(ing, count));
            }
            JsonObject resObj = GsonHelper.getAsJsonObject(json, "result");
            ItemStack result = ShapedRecipe.itemStackFromJson(resObj);
            int ept = Math.max(1, GsonHelper.getAsInt(json, "energy_per_tick", DEFAULT_ENERGY_PER_TICK));
            int time = Math.max(1, GsonHelper.getAsInt(json, "process_time", DEFAULT_PROCESS_TIME));
            return new EnrichmentRecipe(recipeId, List.copyOf(list), result, ept, time);
        }

        @Override
        public EnrichmentRecipe fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buf) {
            int size = buf.readVarInt();
            List<CountedIngredient> list = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                Ingredient ing = Ingredient.fromNetwork(buf);
                int count = buf.readVarInt();
                list.add(new CountedIngredient(ing, count));
            }
            ItemStack result = buf.readItem();
            int ept = buf.readVarInt();
            int time = buf.readVarInt();
            return new EnrichmentRecipe(recipeId, List.copyOf(list), result, ept, time);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, EnrichmentRecipe recipe) {
            buf.writeVarInt(recipe.ingredients().size());
            for (CountedIngredient ci : recipe.ingredients()) {
                ci.ingredient().toNetwork(buf);
                buf.writeVarInt(ci.count());
            }
            buf.writeItem(recipe.result());
            buf.writeVarInt(recipe.energyPerTick());
            buf.writeVarInt(recipe.processTime());
        }
    }
}
