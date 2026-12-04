package com.simpy.simpyadditions.client.screen;

import com.simpy.simpyadditions.menu.CoalGeneratorMenu;
import com.simpy.simpyadditions.util.EnergyFormat;
import com.simpy.simpyadditions.util.MachineTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import java.util.Locale;

/**
 * GUI Screen for all 5 tiers of Coal Generators.
 * Features a solid-fuel slot, animated burning flame indicator, energy bar, and live output info.
 */
public class CoalGeneratorScreen extends BaseMachineScreen<CoalGeneratorMenu> {
    private static final int ENERGY_X = 14;
    private static final int ENERGY_Y = 21;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 52;

    private static final int FLAME_X = 77;
    private static final int FLAME_Y = 30;

    // 14x14 procedural flame mask (0 = transparent, 1 = outer orange-red, 2 = inner gold-yellow)
    private static final int[][] FLAME_MASK = {
            {0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0},
            {0, 0, 0, 0, 0, 1, 1, 0, 0, 0, 0, 0, 0, 0},
            {0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 0, 0, 0, 0},
            {0, 0, 0, 0, 1, 1, 1, 1, 0, 0, 1, 0, 0, 0},
            {0, 0, 1, 0, 1, 1, 2, 1, 1, 0, 1, 1, 0, 0},
            {0, 0, 1, 1, 1, 2, 2, 1, 1, 1, 1, 1, 0, 0},
            {0, 1, 1, 1, 1, 2, 2, 2, 1, 1, 1, 1, 0, 0},
            {0, 1, 1, 2, 1, 2, 2, 2, 1, 2, 1, 1, 1, 0},
            {1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 1, 1, 1, 0},
            {1, 1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 1, 1, 0},
            {1, 1, 1, 2, 2, 2, 2, 2, 2, 2, 1, 1, 1, 0},
            {0, 1, 1, 1, 2, 2, 2, 2, 2, 1, 1, 1, 0, 0},
            {0, 0, 1, 1, 1, 2, 2, 2, 1, 1, 1, 0, 0, 0},
            {0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0}
    };

    public CoalGeneratorScreen(CoalGeneratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 166);
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 73;
    }

    @Override
    protected MachineTier getTier() {
        return this.menu.getTier();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        drawMachinePanel(graphics, x, y, this.imageWidth, this.imageHeight);
        drawPlayerInventorySlots(graphics, x + 8, y + 84, y + 142);

        // Energy bar
        drawEnergyBar(graphics, x + ENERGY_X, y + ENERGY_Y, ENERGY_W, ENERGY_H,
                this.menu.getEnergyStored(), this.menu.getMaxEnergyStored());

        // Center fuel card + slot
        drawInsetCard(graphics, x + 64, y + 23, 40, 49);
        drawSlotFrame(graphics, x + CoalGeneratorMenu.FUEL_SLOT_X, y + CoalGeneratorMenu.FUEL_SLOT_Y);

        // Flame indicator
        drawFlame(graphics, x + FLAME_X, y + FLAME_Y, this.menu.getBurnProgress());

        // Right-side stats card
        int infoX = x + 106;
        int infoY = y + 23;
        drawInsetCard(graphics, infoX, infoY, 64, 49);

        boolean burning = this.menu.isBurning();
        int liveOutput = burning ? getTier().getCoalFePerTick() : 0;

        graphics.drawString(this.font,
                Component.translatable("gui.simpyadditions.output_label"),
                infoX + 4, infoY + 5, COLOR_TEXT_SECONDARY, false);
        graphics.drawString(this.font,
                Component.literal(EnergyFormat.compact(liveOutput) + " FE/t"),
                infoX + 4, infoY + 15, burning ? 0xFFFACC15 : 0xFF6B7280, false);

        graphics.drawString(this.font,
                Component.translatable("gui.simpyadditions.efficiency_label"),
                infoX + 4, infoY + 28, COLOR_TEXT_SECONDARY, false);
        graphics.drawString(this.font,
                Component.literal(String.format(Locale.US, "%.1fx", getTier().getCoalEfficiency())),
                infoX + 4, infoY + 38, 0xFF4ADE80, false);

        // Compact energy readout on left next to bar
        int pct = this.menu.getMaxEnergyStored() > 0
                ? Math.round((this.menu.getEnergyStored() * 100.0f) / this.menu.getMaxEnergyStored())
                : 0;
        graphics.drawCenteredString(this.font, Component.literal(pct + "%"), x + 47, y + 43, COLOR_TEXT_SECONDARY);
    }

    private void drawFlame(GuiGraphics graphics, int x, int y, float progress) {
        int rows = FLAME_MASK.length;
        int litRows = progress > 0.0f ? Math.max(1, Math.round(rows * progress)) : 0;
        int litStartRow = rows - litRows;

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < FLAME_MASK[row].length; col++) {
                int pixel = FLAME_MASK[row][col];
                if (pixel == 0) {
                    continue;
                }
                int color;
                if (row >= litStartRow && litRows > 0) {
                    color = (pixel == 2) ? 0xFFFFE066 : 0xFFFF6B1A;
                } else {
                    color = 0xFF2B313F;
                }
                graphics.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        int barX = this.leftPos + ENERGY_X;
        int barY = this.topPos + ENERGY_Y;
        if (isMouseOverArea(mouseX, mouseY, barX - 1, barY - 1, ENERGY_W + 2, ENERGY_H + 2)) {
            int stored = this.menu.getEnergyStored();
            int max = this.menu.getMaxEnergyStored();
            int rate = this.menu.isBurning() ? getTier().getCoalFePerTick() : 0;
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("tooltip.simpyadditions.energy_stored",
                                    EnergyFormat.exact(stored), EnergyFormat.exact(max))
                            .withStyle(ChatFormatting.WHITE),
                    Component.translatable("tooltip.simpyadditions.energy_generation",
                                    EnergyFormat.exact(rate))
                            .withStyle(ChatFormatting.YELLOW)
            ), mouseX, mouseY);
        } else if (isMouseOverArea(mouseX, mouseY, this.leftPos + FLAME_X, this.topPos + FLAME_Y, 14, 14)) {
            if (this.menu.isBurning()) {
                String sec = String.format(Locale.US, "%.1f", this.menu.getBurnTime() / 20.0);
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.translatable("tooltip.simpyadditions.burn_remaining", sec)
                                .withStyle(ChatFormatting.GOLD)
                ), mouseX, mouseY);
            } else {
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.translatable("tooltip.simpyadditions.idle")
                                .withStyle(ChatFormatting.GRAY)
                ), mouseX, mouseY);
            }
        }
    }
}
