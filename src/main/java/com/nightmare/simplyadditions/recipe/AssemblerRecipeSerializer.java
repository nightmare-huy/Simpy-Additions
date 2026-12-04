package com.nightmare.simplyadditions.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

/**
 * NeoForge 1.21.1 {@link RecipeSerializer} for {@link AssemblerRecipe} using
 * {@link MapCodec} (JSON) and {@link StreamCodec} (network sync).
 */
public final class AssemblerRecipeSerializer implements RecipeSerializer<AssemblerRecipe> {
    public static final MapCodec<AssemblerRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    ShapedRecipePattern.MAP_CODEC.forGetter(AssemblerRecipe::getPattern),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(AssemblerRecipe::getResult),
                    ExtraCodecs.POSITIVE_INT.fieldOf("energy_cost").forGetter(AssemblerRecipe::getEnergyCost),
                    ExtraCodecs.POSITIVE_INT.fieldOf("process_time").forGetter(AssemblerRecipe::getProcessTime),
                    Codec.intRange(1, 3).optionalFieldOf("required_tier", 1).forGetter(AssemblerRecipe::getRequiredTier)
            ).apply(instance, AssemblerRecipe::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, AssemblerRecipe> STREAM_CODEC = StreamCodec.composite(
            ShapedRecipePattern.STREAM_CODEC, AssemblerRecipe::getPattern,
            ItemStack.STREAM_CODEC, AssemblerRecipe::getResult,
            ByteBufCodecs.VAR_INT, AssemblerRecipe::getEnergyCost,
            ByteBufCodecs.VAR_INT, AssemblerRecipe::getProcessTime,
            ByteBufCodecs.VAR_INT, AssemblerRecipe::getRequiredTier,
            AssemblerRecipe::new
    );

    @Override
    public MapCodec<AssemblerRecipe> codec() {
        return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, AssemblerRecipe> streamCodec() {
        return STREAM_CODEC;
    }
}
