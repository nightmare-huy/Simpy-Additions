package com.nightmare.simplyadditions.compat.jei;

import com.nightmare.simplyadditions.recipe.EnrichmentRecipe;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.util.EnergyFormat;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Bonus JEI recipe category for the Enrichment Chamber ({@code simplyadditions:enrichment})
 * so custom alloy recipes are clearly visible alongside Assembler recipes in ATM10 TTS.
 */
public final class EnrichmentRecipeCategory implements IRecipeCategory<EnrichmentRecipe> {
    public static final int WIDTH = 152;
    public static final int HEIGHT = 64;

    private static final int GRID_X = 12;
    private static final int GRID_Y = 10;
    private static final int OUTPUT_X = 118;
    private static final int OUTPUT_Y = 19;
    private static final int BAR_X = 60;
    private static final int BAR_Y = 23;
    private static final int BAR_W = 44;
    private static final int BAR_H = 10;

    private final IDrawable background;
    private final IDrawable icon;

    public EnrichmentRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                new ItemStack(ModBlocks.ENRICHMENT_CHAMBER.get()));
    }

    @Override
    public RecipeType<EnrichmentRecipe> getRecipeType() {
        return SimplyJeiPlugin.ENRICHMENT_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.simplyadditions.enrichment_chamber");
    }

    @SuppressWarnings("removal")
    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, EnrichmentRecipe recipe, IFocusGroup focuses) {
        List<EnrichmentRecipe.CountedIngredient> inputs = recipe.ingredients();
        for (int i = 0; i < 4; i++) {
            int col = i % 2;
            int row = i / 2;
            var slot = builder.addSlot(RecipeIngredientRole.INPUT, GRID_X + col * 18 + 1, GRID_Y + row * 18 + 1);
            if (i < inputs.size()) {
                EnrichmentRecipe.CountedIngredient ci = inputs.get(i);
                List<ItemStack> stacks = Arrays.stream(ci.ingredient().getItems())
                        .map(s -> s.copyWithCount(ci.count()))
                        .toList();
                slot.addItemStacks(stacks);
            }
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X + 1, OUTPUT_Y + 1)
                .addItemStack(recipe.result().copy());
    }

    @Override
    public void draw(EnrichmentRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        graphics.fill(0, 0, WIDTH, HEIGHT, 0xFFC6C6C6);
        graphics.fill(0, 0, WIDTH, 1, 0xFF373737);
        graphics.fill(0, 0, 1, HEIGHT, 0xFF373737);
        graphics.fill(0, HEIGHT - 1, WIDTH, HEIGHT, 0xFFFFFFFF);
        graphics.fill(WIDTH - 1, 0, WIDTH, HEIGHT, 0xFFFFFFFF);

        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                drawSlot(graphics, GRID_X + col * 18, GRID_Y + row * 18);
            }
        }
        drawSlot(graphics, OUTPUT_X, OUTPUT_Y);

        long cycleMs = Math.max(800L, recipe.processTime() * 50L);
        float progress = (float) (System.currentTimeMillis() % cycleMs) / (float) cycleMs;
        graphics.fill(BAR_X, BAR_Y, BAR_X + BAR_W, BAR_Y + BAR_H, 0xFF373737);
        graphics.fill(BAR_X + 1, BAR_Y + 1, BAR_X + BAR_W, BAR_Y + BAR_H, 0xFFFFFFFF);
        graphics.fill(BAR_X + 1, BAR_Y + 1, BAR_X + BAR_W - 1, BAR_Y + BAR_H - 1, 0xFF3A3A3A);
        int fillW = Math.round((BAR_W - 2) * progress);
        if (fillW > 0) {
            graphics.fillGradient(BAR_X + 1, BAR_Y + 1, BAR_X + 1 + fillW, BAR_Y + BAR_H - 1, 0xFFD97706, 0xFFF59E0B);
        }

        Font font = Minecraft.getInstance().font;
        int totalFe = recipe.energyPerTick() * recipe.processTime();
        String timeStr = String.format(Locale.ROOT, "%.1fs", recipe.processTime() / 20.0);
        Component info = Component.literal(EnergyFormat.exact(totalFe) + " FE  •  " + recipe.energyPerTick() + " FE/t  •  " + timeStr);
        graphics.drawString(font, info, 10, HEIGHT - 11, 0xFF92400E, false);
    }

    private static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
}
