package com.nightmare.simplyadditions.compat.jei;

import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.client.screen.EnrichmentChamberScreen;
import com.nightmare.simplyadditions.client.screen.SimplyAssemblerScreen;
import com.nightmare.simplyadditions.menu.EnrichmentChamberMenu;
import com.nightmare.simplyadditions.menu.SimplyAssemblerMenu;
import com.nightmare.simplyadditions.recipe.AssemblerRecipe;
import com.nightmare.simplyadditions.recipe.EnrichmentRecipe;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.registry.ModMenus;
import com.nightmare.simplyadditions.registry.ModRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.Comparator;
import java.util.List;

/**
 * Optional JEI 1.21.1 integration discovered automatically via {@link JeiPlugin} when JEI is present.
 * Registers recipe categories, catalysts, click areas, and {@code [+]} transfer handlers for both
 * Simply Assemblers ({@code simplyadditions:assembler}) and the Enrichment Chamber ({@code simplyadditions:enrichment}).
 */
@JeiPlugin
public final class SimplyJeiPlugin implements IModPlugin {
    public static final ResourceLocation PLUGIN_UID = SimplyAdditions.id("jei_plugin");

    public static final RecipeType<AssemblerRecipe> ASSEMBLER_TYPE =
            RecipeType.create(SimplyAdditions.MOD_ID, "assembler", AssemblerRecipe.class);

    public static final RecipeType<EnrichmentRecipe> ENRICHMENT_TYPE =
            RecipeType.create(SimplyAdditions.MOD_ID, "enrichment", EnrichmentRecipe.class);

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new AssemblerRecipeCategory(guiHelper),
                new EnrichmentRecipeCategory(guiHelper)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        RecipeManager manager = level.getRecipeManager();

        List<AssemblerRecipe> assemblerRecipes = manager.getAllRecipesFor(ModRecipes.ASSEMBLER_TYPE.get())
                .stream()
                .map(RecipeHolder::value)
                .sorted(Comparator.comparingInt(AssemblerRecipe::getRequiredTier)
                        .thenComparingInt(AssemblerRecipe::getEnergyCost))
                .toList();
        registration.addRecipes(ASSEMBLER_TYPE, assemblerRecipes);

        List<EnrichmentRecipe> enrichmentRecipes = manager.getAllRecipesFor(ModRecipes.ENRICHMENT_TYPE.get())
                .stream()
                .map(RecipeHolder::value)
                .toList();
        registration.addRecipes(ENRICHMENT_TYPE, enrichmentRecipes);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BASIC_ASSEMBLER.get()), ASSEMBLER_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ADVANCED_ASSEMBLER.get()), ASSEMBLER_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ULTIMATE_ASSEMBLER.get()), ASSEMBLER_TYPE);

        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ENRICHMENT_CHAMBER.get()), ENRICHMENT_TYPE);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        // 3x3 crafting grid (slots 0..8), player inventory (slots 10..45)
        registration.addRecipeTransferHandler(
                SimplyAssemblerMenu.class,
                ModMenus.SIMPLY_ASSEMBLER.get(),
                ASSEMBLER_TYPE,
                0, 9,
                10, 36
        );
        // 2x2 enrichment inputs (slots 0..3), player inventory (slots 5..40)
        registration.addRecipeTransferHandler(
                EnrichmentChamberMenu.class,
                ModMenus.ENRICHMENT_CHAMBER.get(),
                ENRICHMENT_TYPE,
                0, 4,
                5, 36
        );
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(
                SimplyAssemblerScreen.class,
                SimplyAssemblerScreen.PROGRESS_X,
                SimplyAssemblerScreen.PROGRESS_Y,
                SimplyAssemblerScreen.PROGRESS_W + 4,
                SimplyAssemblerScreen.PROGRESS_H,
                ASSEMBLER_TYPE
        );
        registration.addRecipeClickArea(
                EnrichmentChamberScreen.class,
                96, 51, 42, 10,
                ENRICHMENT_TYPE
        );
    }
}
