package com.simpy.simpyadditions.compat.jei;

import com.simpy.simpyadditions.SimpyAdditions;
import com.simpy.simpyadditions.client.screen.EnrichmentChamberScreen;
import com.simpy.simpyadditions.client.screen.SimpyAssemblerScreen;
import com.simpy.simpyadditions.menu.EnrichmentChamberMenu;
import com.simpy.simpyadditions.menu.SimpyAssemblerMenu;
import com.simpy.simpyadditions.recipe.AssemblerRecipe;
import com.simpy.simpyadditions.recipe.EnrichmentRecipe;
import com.simpy.simpyadditions.registry.ModBlocks;
import com.simpy.simpyadditions.registry.ModMenus;
import com.simpy.simpyadditions.registry.ModRecipes;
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
 * Simpy Assemblers ({@code simpyadditions:assembler}) and the Enrichment Chamber ({@code simpyadditions:enrichment}).
 */
@JeiPlugin
public final class SimpyJeiPlugin implements IModPlugin {
    public static final ResourceLocation PLUGIN_UID = SimpyAdditions.id("jei_plugin");

    public static final RecipeType<AssemblerRecipe> ASSEMBLER_TYPE =
            RecipeType.create(SimpyAdditions.MOD_ID, "assembler", AssemblerRecipe.class);

    public static final RecipeType<EnrichmentRecipe> ENRICHMENT_TYPE =
            RecipeType.create(SimpyAdditions.MOD_ID, "enrichment", EnrichmentRecipe.class);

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
                SimpyAssemblerMenu.class,
                ModMenus.SIMPY_ASSEMBLER.get(),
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
                SimpyAssemblerScreen.class,
                SimpyAssemblerScreen.PROGRESS_X,
                SimpyAssemblerScreen.PROGRESS_Y,
                SimpyAssemblerScreen.PROGRESS_W + 4,
                SimpyAssemblerScreen.PROGRESS_H,
                ASSEMBLER_TYPE
        );
        registration.addRecipeClickArea(
                EnrichmentChamberScreen.class,
                96, 51, 42, 10,
                ENRICHMENT_TYPE
        );
    }
}
