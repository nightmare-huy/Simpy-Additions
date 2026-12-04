package com.nightmare.simplyadditions.client.screen;

import com.nightmare.simplyadditions.menu.EnrichmentChamberMenu;
import com.nightmare.simplyadditions.util.EnergyFormat;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * Classic Vanilla Minecraft style GUI ({@code #C6C6C6}) for the Enrichment Chamber.
 */
public class EnrichmentChamberScreen extends BaseMachineScreen<EnrichmentChamberMenu> {
    private static final int GUI_WIDTH = 212;
    private static final int GUI_HEIGHT = 186;
    private static final int ENERGY_X = 12;
    private static final int ENERGY_Y = 28;
    private static final int ENERGY_W = 18;
    private static final int ENERGY_H = 60;

    public EnrichmentChamberScreen(EnrichmentChamberMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
        this.inventoryLabelX = EnrichmentChamberMenu.PLAYER_INV_X;
        this.inventoryLabelY = EnrichmentChamberMenu.PLAYER_INV_Y - 11;
    }

    @Override
    protected MachineTier getTier() {
        return MachineTier.BASIC;
    }

    @Override
    protected String getBadgeText() {
        return "EC";
    }

    @Override
    protected int getBadgeColor() {
        return 0xFFE59A4B;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawVanillaPanel(graphics, leftPos, topPos, imageWidth, imageHeight);

        // Energy bar on left
        drawPlasmaEnergyBar(graphics, leftPos + ENERGY_X, topPos + ENERGY_Y, ENERGY_W, ENERGY_H,
                menu.getEnergyStored(), menu.getEnergyCapacity());

        // Recessed processing chamber box
        drawVanillaInset(graphics, leftPos + 38, topPos + 27, 162, 62);

        // 2x2 Input slots
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 2; col++) {
                drawVanillaSlot(graphics,
                        leftPos + EnrichmentChamberMenu.INPUT_GRID_X + col * 18,
                        topPos + EnrichmentChamberMenu.INPUT_GRID_Y + row * 18);
            }
        }

        // Large classic vanilla-beveled output frame
        int ox = leftPos + EnrichmentChamberMenu.OUTPUT_SLOT_X;
        int oy = topPos + EnrichmentChamberMenu.OUTPUT_SLOT_Y;
        graphics.fill(ox - 4, oy - 4, ox + 20, oy + 20, VANILLA_DARK_SHADOW);
        graphics.fill(ox - 3, oy - 3, ox + 20, oy + 20, VANILLA_HIGHLIGHT);
        graphics.fill(ox - 3, oy - 3, ox + 19, oy + 19, 0xFFA2A2A2);
        drawVanillaSlot(graphics, ox, oy);

        // Progress bar & arrow between input grid and output slot
        int barX = leftPos + 96;
        int barY = topPos + 51;
        int barW = 42;
        int barH = 10;
        float ratio = (float) menu.getProgress() / menu.getMaxProgress();
        drawVanillaHorizontalBar(graphics, barX, barY, barW, barH, ratio, 0xFFD97706, 0xFFF59E0B);

        // Player inventory slots
        drawPlayerInventorySlots(graphics,
                leftPos + EnrichmentChamberMenu.PLAYER_INV_X,
                topPos + EnrichmentChamberMenu.PLAYER_INV_Y,
                topPos + EnrichmentChamberMenu.HOTBAR_Y);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);

        graphics.drawString(this.font, Component.translatable("gui.simplyadditions.enrichment.inputs"),
                50, 30, COLOR_TEXT_SECONDARY, false);
        drawScaledCenteredText(graphics, Component.translatable("gui.simplyadditions.enrichment.output"),
                EnrichmentChamberMenu.OUTPUT_SLOT_X + 8, 30, 44, COLOR_TEXT_SECONDARY, false);

        int pct = Math.round(((float) menu.getProgress() / menu.getMaxProgress()) * 100.0f);
        drawScaledCenteredText(graphics, Component.literal(pct + "%"), 117, 41, 42,
                menu.isActive() ? COLOR_TEXT_AMBER : COLOR_TEXT_SECONDARY, false);

        Component costText = Component.literal("-" + EnergyFormat.exact(menu.getCostPerTick()) + " FE/t");
        drawScaledCenteredText(graphics, costText, 117, 65, 52,
                menu.isActive() ? COLOR_TEXT_AMBER : COLOR_TEXT_SECONDARY, false);

        Component status = menu.isActive()
                ? Component.translatable("gui.simplyadditions.enrichment.working")
                : Component.translatable("gui.simplyadditions.enrichment.idle");
        drawScaledCenteredText(graphics, status, 117, 76, 80,
                menu.isActive() ? COLOR_TEXT_GREEN : COLOR_TEXT_SECONDARY, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        if (isMouseOverArea(mouseX, mouseY, leftPos + ENERGY_X, topPos + ENERGY_Y, ENERGY_W, ENERGY_H)) {
            int stored = menu.getEnergyStored();
            int cap = menu.getEnergyCapacity();
            int pct = cap > 0 ? Math.round((stored * 100.0f) / cap) : 0;
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("gui.simplyadditions.energy_tooltip",
                            EnergyFormat.exact(stored), EnergyFormat.exact(cap)).withStyle(ChatFormatting.AQUA),
                    Component.literal(pct + "%").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
        }
    }
}
