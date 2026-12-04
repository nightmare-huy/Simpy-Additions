package com.nightmare.simplyadditions.registry;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.recipe.AssemblerRecipe;
import com.nightmare.simplyadditions.recipe.AssemblerRecipeSerializer;
import com.nightmare.simplyadditions.recipe.EnrichmentRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers custom {@link RecipeType} and {@link RecipeSerializer} entries for Simply Additions.
 */
public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, SimplyAdditions.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, SimplyAdditions.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<EnrichmentRecipe>> ENRICHMENT_TYPE =
            RECIPE_TYPES.register("enrichment", () -> RecipeType.simple(SimplyAdditions.id("enrichment")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<EnrichmentRecipe>> ENRICHMENT_SERIALIZER =
            RECIPE_SERIALIZERS.register("enrichment", EnrichmentRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<AssemblerRecipe>> ASSEMBLER_TYPE =
            RECIPE_TYPES.register("assembler", () -> RecipeType.simple(SimplyAdditions.id("assembler")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AssemblerRecipe>> ASSEMBLER_SERIALIZER =
            RECIPE_SERIALIZERS.register("assembler", AssemblerRecipeSerializer::new);

    private ModRecipes() {
    }

    public static void register(IEventBus modEventBus) {
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
    }
}
