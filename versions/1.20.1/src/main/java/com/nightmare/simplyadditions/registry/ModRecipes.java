package com.nightmare.simplyadditions.registry;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.recipe.AssemblerRecipe;
import com.nightmare.simplyadditions.recipe.AssemblerRecipeSerializer;
import com.nightmare.simplyadditions.recipe.EnrichmentRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, SimplyAdditions.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, SimplyAdditions.MOD_ID);

    public static final RegistryObject<RecipeType<EnrichmentRecipe>> ENRICHMENT_TYPE =
            RECIPE_TYPES.register("enrichment", () -> RecipeType.simple(SimplyAdditions.id("enrichment")));

    public static final RegistryObject<RecipeSerializer<EnrichmentRecipe>> ENRICHMENT_SERIALIZER =
            RECIPE_SERIALIZERS.register("enrichment", EnrichmentRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<AssemblerRecipe>> ASSEMBLER_TYPE =
            RECIPE_TYPES.register("assembler", () -> RecipeType.simple(SimplyAdditions.id("assembler")));

    public static final RegistryObject<RecipeSerializer<AssemblerRecipe>> ASSEMBLER_SERIALIZER =
            RECIPE_SERIALIZERS.register("assembler", AssemblerRecipeSerializer::new);

    private ModRecipes() {
    }

    public static void register(IEventBus modEventBus) {
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
    }
}
