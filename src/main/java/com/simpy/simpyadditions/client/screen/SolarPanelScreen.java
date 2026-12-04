package com.simpy.simpyadditions.client.screen;

import com.simpy.simpyadditions.blockentity.SolarPanelBlockEntity.SolarStatus;
import com.simpy.simpyadditions.menu.SolarPanelMenu;
import com.simpy.simpyadditions.util.EnergyFormat;
import com.simpy.simpyadditions.util.MachineTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * GUI Screen for all 5 tiers of Solar Panels.
 * Displays an energy gauge, clear daylight status ({@code Daylight Active} / {@code Blocked}),
 * and live energy generation in {@code FE/t}.
 */
public class SolarPanelScreen extends BaseMachineScreen<SolarPanelMenu> {
    private static final int ENERGY_X = 14;
    private static final int ENERGY_Y = 21;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 52;

    public SolarPanelScreen(SolarPanelMenu menu, Inventory playerInventory, Component title) {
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

        // Main status card
        int cardX = x + 38;
        int cardY = y + 21;
        int cardW = 130;
        int cardH = 52;
        drawInsetCard(graphics, cardX, cardY, cardW, cardH);

        SolarStatus status = this.menu.getStatus();
        boolean active = status == SolarStatus.ACTIVE;

        // Procedural sun / blocked indicator icon on left of status card
        drawSunIcon(graphics, cardX + 8, cardY + 10, active);

        // Buffer percentage below sun icon
        int stored = this.menu.getEnergyStored();
        int max = this.menu.getMaxEnergyStored();
        int pct = max > 0 ? Math.round((stored * 100.0f) / max) : 0;
        graphics.drawCenteredString(this.font, Component.literal(pct + "%"), cardX + 17, cardY + 36, COLOR_TEXT_SECONDARY);

        // Status label
        Component statusText = Component.translatable("gui.simpyadditions.solar.status." + status.getKey());
        int statusColor = active ? 0xFF4ADE80 : 0xFFF87171;
        graphics.drawString(this.font, statusText, cardX + 34, cardY + 10, statusColor, false);

        // Live FE/t generation readout
        Component outputText = Component.translatable(
                "gui.simpyadditions.solar.output",
                EnergyFormat.exact(this.menu.getCurrentOutput())
        );
        graphics.drawString(this.font, outputText, cardX + 34, cardY + 23,
                active ? 0xFFFACC15 : COLOR_TEXT_SECONDARY, false);

        // Compact stored / max FE line
        Component bufferText = Component.literal(
                EnergyFormat.compact(stored) + " / " + EnergyFormat.compact(max) + " FE"
        );
        graphics.drawString(this.font, bufferText, cardX + 34, cardY + 36, COLOR_TEXT_SECONDARY, false);
    }

    private void drawSunIcon(GuiGraphics graphics, int x, int y, boolean active) {
        int coreColor = active ? 0xFFFFE066 : 0xFF4B5563;
        int rimColor = active ? 0xFFF59E0B : 0xFF374151;
        int rayColor = active ? 0x88FDE047 : 0x00000000;

        // Subtle outer rays when active
        if (active) {
            graphics.fill(x + 8, y - 2, x + 10, y + 1, rayColor);
            graphics.fill(x + 8, y + 17, x + 10, y + 20, rayColor);
            graphics.fill(x - 2, y + 8, x + 1, y + 10, rayColor);
            graphics.fill(x + 17, y + 8, x + 20, y + 10, rayColor);
            graphics.fill(x + 1, y + 1, x + 3, y + 3, rayColor);
            graphics.fill(x + 15, y + 1, x + 17, y + 3, rayColor);
            graphics.fill(x + 1, y + 15, x + 3, y + 17, rayColor);
            graphics.fill(x + 15, y + 15, x + 17, y + 17, rayColor);
        }

        // Rounded 12x12 solar disc
        graphics.fill(x + 4, y + 3, x + 14, y + 15, rimColor);
        graphics.fill(x + 3, y + 4, x + 15, y + 14, rimColor);
        graphics.fill(x + 5, y + 5, x + 13, y + 13, coreColor);

        // Diagonal slash when blocked/inactive
        if (!active) {
            for (int i = 0; i < 14; i++) {
                graphics.fill(x + 2 + i, y + 15 - i, x + 4 + i, y + 16 - i, 0xFFEF4444);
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
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("tooltip.simpyadditions.energy_stored",
                                    EnergyFormat.exact(stored), EnergyFormat.exact(max))
                            .withStyle(ChatFormatting.WHITE),
                    Component.translatable("tooltip.simpyadditions.energy_generation",
                                    EnergyFormat.exact(this.menu.getCurrentOutput()))
                            .withStyle(ChatFormatting.YELLOW)
            ), mouseX, mouseY);
        }
    }
}
