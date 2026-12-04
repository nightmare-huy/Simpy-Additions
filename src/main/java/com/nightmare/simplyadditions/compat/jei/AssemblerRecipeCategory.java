package com.nightmare.simplyadditions.compat.jei;

import com.nightmare.simplyadditions.recipe.AssemblerRecipe;
import com.nightmare.simplyadditions.registry.ModBlocks;
import com.nightmare.simplyadditions.util.AssemblerTier;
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
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

import java.util.Locale;

/**
 * JEI recipe category for Simply Assemblers ({@code simplyadditions:assembler}).
 * Renders the 3x3 shaped grid, animated progress bar, output slot, FE energy cost,
 * duration at the minimum required tier, and a color-coded {@code Tier 1 / 2 / 3} badge.
 */
public final class AssemblerRecipeCategory implements IRecipeCategory<AssemblerRecipe> {
    public static final int WIDTH = 166;
    public static final int HEIGHT = 82;

    private static final int GRID_X = 8;
    private static final int GRID_Y = 14;
    private static final int OUTPUT_X = 134;
    private static final int OUTPUT_Y = 32;
    private static final int BAR_X = 72;
    private static final int BAR_Y = 35;
    private static final int BAR_W = 48;
    private static final int BAR_H = 10;

    private final IDrawable background;
    private final IDrawable icon;

    public AssemblerRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                new ItemStack(ModBlocks.BASIC_ASSEMBLER.get()));
    }

    @Override
    public RecipeType<AssemblerRecipe> getRecipeType() {
        return SimplyJeiPlugin.ASSEMBLER_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("gui.simplyadditions.jei.assembler_title");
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
    public void setRecipe(IRecipeLayoutBuilder builder, AssemblerRecipe recipe, IFocusGroup focuses) {
        ShapedRecipePattern pattern = recipe.getPattern();
        int patW = pattern.width();
        int patH = pattern.height();
        NonNullList<Ingredient> ingredients = pattern.ingredients();

        // Always populate all 9 grid slots in row-major order so [+] transfer maps 1:1 to slots 0..8
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                var slot = builder.addSlot(RecipeIngredientRole.INPUT, GRID_X + col * 18 + 1, GRID_Y + row * 18 + 1);
                if (row < patH && col < patW) {
                    Ingredient ing = ingredients.get(row * patW + col);
                    if (!ing.isEmpty()) {
                        slot.addIngredients(ing);
                    }
                }
            }
        }

        builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X + 1, OUTPUT_Y + 1)
                .addItemStack(recipe.getResult().copy());
    }

    @Override
    public void draw(AssemblerRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        // Subtle Vanilla #C6C6C6 inset panel
        graphics.fill(0, 0, WIDTH, HEIGHT, 0xFFC6C6C6);
        graphics.fill(0, 0, WIDTH, 1, 0xFF373737);
        graphics.fill(0, 0, 1, HEIGHT, 0xFF373737);
        graphics.fill(0, HEIGHT - 1, WIDTH, HEIGHT, 0xFFFFFFFF);
        graphics.fill(WIDTH - 1, 0, WIDTH, HEIGHT, 0xFFFFFFFF);

        // 3x3 recessed vanilla slots
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                drawSlot(graphics, GRID_X + col * 18, GRID_Y + row * 18);
            }
        }

        // Output beveled frame & slot
        graphics.fill(OUTPUT_X - 3, OUTPUT_Y - 3, OUTPUT_X + 21, OUTPUT_Y + 21, 0xFF373737);
        graphics.fill(OUTPUT_X - 2, OUTPUT_Y - 2, OUTPUT_X + 21, OUTPUT_Y + 21, 0xFFFFFFFF);
        graphics.fill(OUTPUT_X - 2, OUTPUT_Y - 2, OUTPUT_X + 20, OUTPUT_Y + 20, 0xFFA2A2A2);
        drawSlot(graphics, OUTPUT_X, OUTPUT_Y);

        // Animated progress bar
        AssemblerTier minTier = AssemblerTier.byLevel(recipe.getRequiredTier());
        int realTicks = recipe.computeRealProcessTime(minTier);
        long cycleMs = Math.max(800L, realTicks * 50L);
        float progress = (float) (System.currentTimeMillis() % cycleMs) / (float) cycleMs;

        graphics.fill(BAR_X, BAR_Y, BAR_X + BAR_W, BAR_Y + BAR_H, 0xFF373737);
        graphics.fill(BAR_X + 1, BAR_Y + 1, BAR_X + BAR_W, BAR_Y + BAR_H, 0xFFFFFFFF);
        graphics.fill(BAR_X + 1, BAR_Y + 1, BAR_X + BAR_W - 1, BAR_Y + BAR_H - 1, 0xFF3A3A3A);
        int fillW = Math.round((BAR_W - 2) * progress);
        if (fillW > 0) {
            graphics.fillGradient(BAR_X + 1, BAR_Y + 1, BAR_X + 1 + fillW, BAR_Y + BAR_H - 1, 0xFF2563EB, 0xFF38BDF8);
        }
        // Arrow head
        int ax = BAR_X + BAR_W + 1;
        int ay = BAR_Y + BAR_H / 2;
        graphics.fill(ax, ay - 3, ax + 1, ay + 4, 0xFF555555);
        graphics.fill(ax + 1, ay - 2, ax + 2, ay + 3, 0xFF555555);
        graphics.fill(ax + 2, ay - 1, ax + 3, ay + 2, 0xFF555555);
        graphics.fill(ax + 3, ay, ax + 4, ay + 1, 0xFF555555);

        Font font = Minecraft.getInstance().font;

        // Required Tier badge (top bar, color-coded)
        int badgeBg = switch (recipe.getRequiredTier()) {
            case 2 -> 0xFF7A5A12;
            case 3 -> 0xFF155E63;
            default -> 0xFF6B3E26;
        };
        Component tierText = Component.translatable("gui.simplyadditions.jei.required_tier", recipe.getRequiredTier());
        int tw = font.width(tierText);
        int bx = WIDTH - tw - 12;
        graphics.fill(bx, 3, WIDTH - 5, 14, 0xFF2B2B2B);
        graphics.fill(bx + 1, 4, WIDTH - 6, 13, badgeBg);
        graphics.drawString(font, tierText, bx + 4, 5, 0xFFFFFFFF, false);

        // Energy cost & time labels (bottom & above bar)
        int fePerTick = Math.max(1, (int) Math.ceil((double) recipe.getEnergyCost() / realTicks));
        String secStr = String.format(Locale.ROOT, "%.1fs", realTicks / 20.0);
        Component timeLine = Component.literal(secStr + " (" + EnergyFormat.compact(fePerTick) + " FE/t)");
        int timeW = font.width(timeLine);
        graphics.drawString(font, timeLine, Math.max(66, (BAR_X + BAR_W / 2) - timeW / 2), 23, 0xFF404040, false);

        Component energyLine = Component.translatable("gui.simplyadditions.jei.energy_cost",
                EnergyFormat.exact(recipe.getEnergyCost()));
        graphics.drawString(font, energyLine, 8, HEIGHT - 11, 0xFF1E40AF, false);
    }

    private static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
}
