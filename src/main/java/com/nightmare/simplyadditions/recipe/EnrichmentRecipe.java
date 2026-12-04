package com.nightmare.simplyadditions.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom NeoForge 1.21.1 {@link Recipe} for the Enrichment Chamber ({@code simplyadditions:enrichment}).
 * Supports 1 to 4 order-independent counted ingredients ({@link CountedIngredient}) using
 * {@link MapCodec} and {@link StreamCodec}.
 */
public record EnrichmentRecipe(
        List<CountedIngredient> ingredients,
        ItemStack result,
        int energyPerTick,
        int processTime
) implements Recipe<EnrichmentRecipeInput> {
    public static final int DEFAULT_ENERGY_PER_TICK = 200;
    public static final int DEFAULT_PROCESS_TIME = 60;

    /**
     * An {@link Ingredient} paired with a required item count (default {@code 1}).
     */
    public record CountedIngredient(Ingredient ingredient, int count) {
        public static final Codec<CountedIngredient> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(CountedIngredient::ingredient),
                        ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(CountedIngredient::count)
                ).apply(instance, CountedIngredient::new)
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, CountedIngredient> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, CountedIngredient::ingredient,
                ByteBufCodecs.VAR_INT, CountedIngredient::count,
                CountedIngredient::new
        );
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

    /**
     * Consumes the matched ingredient counts from slots {@code [0, inputSlotCount)} of {@code handler}.
     *
     * @return {@code true} if all ingredients were found and consumed
     */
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
    public ItemStack assemble(EnrichmentRecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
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
        public static final MapCodec<EnrichmentRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                        CountedIngredient.CODEC.listOf(1, 4).fieldOf("ingredients").forGetter(EnrichmentRecipe::ingredients),
                        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(EnrichmentRecipe::result),
                        ExtraCodecs.POSITIVE_INT.optionalFieldOf("energy_per_tick", DEFAULT_ENERGY_PER_TICK)
                                .forGetter(EnrichmentRecipe::energyPerTick),
                        ExtraCodecs.POSITIVE_INT.optionalFieldOf("process_time", DEFAULT_PROCESS_TIME)
                                .forGetter(EnrichmentRecipe::processTime)
                ).apply(instance, EnrichmentRecipe::new)
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, EnrichmentRecipe> STREAM_CODEC = StreamCodec.composite(
                CountedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list(4)), EnrichmentRecipe::ingredients,
                ItemStack.STREAM_CODEC, EnrichmentRecipe::result,
                ByteBufCodecs.VAR_INT, EnrichmentRecipe::energyPerTick,
                ByteBufCodecs.VAR_INT, EnrichmentRecipe::processTime,
                EnrichmentRecipe::new
        );

        @Override
        public MapCodec<EnrichmentRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, EnrichmentRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
