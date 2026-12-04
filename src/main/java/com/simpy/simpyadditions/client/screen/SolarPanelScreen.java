package com.simpy.simpyadditions.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.simpy.simpyadditions.SimpyAdditions;
import com.simpy.simpyadditions.blockentity.SolarPanelBlockEntity.SolarStatus;
import com.simpy.simpyadditions.menu.SolarPanelMenu;
import com.simpy.simpyadditions.util.EnergyFormat;
import com.simpy.simpyadditions.util.MachineTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * Futuristic GUI Screen for all 5 tiers of Solar Panels.
 * Displays a real blazing sun photo ({@code sun_active.png} / eclipse {@code sun_blocked.png})
 * over a cosmic deep-space nebula backdrop ({@code space_bg.png}) with live FE telemetry.
 */
public class SolarPanelScreen extends BaseMachineScreen<SolarPanelMenu> {
    private static final ResourceLocation TEX_SUN_ACTIVE = SimpyAdditions.id("textures/gui/sun_active.png");
    private static final ResourceLocation TEX_SUN_BLOCKED = SimpyAdditions.id("textures/gui/sun_blocked.png");

    private static final int ENERGY_X = 12;
    private static final int ENERGY_Y = 27;
    private static final int ENERGY_W = 18;
    private static final int ENERGY_H = 62;

    public SolarPanelScreen(SolarPanelMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 212, 182);
        this.inventoryLabelX = SolarPanelMenu.PLAYER_INV_X;
        this.inventoryLabelY = 94;
    }

    @Override
    protected MachineTier getTier() {
        return this.menu.getTier();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        int accent = getTier().getAccentColor();
        int accentRgb = accent & 0x00FFFFFF;

        drawFuturisticPanel(graphics, x, y, this.imageWidth, this.imageHeight, y + 91);
        drawPlayerInventorySlots(graphics,
                x + SolarPanelMenu.PLAYER_INV_X,
                y + SolarPanelMenu.PLAYER_INV_Y,
                y + SolarPanelMenu.HOTBAR_Y);

        // Left real-photo plasma lightning FE bar
        drawPlasmaEnergyBar(graphics, x + ENERGY_X, y + ENERGY_Y, ENERGY_W, ENERGY_H,
                this.menu.getEnergyStored(), this.menu.getMaxEnergyStored());

        SolarStatus status = this.menu.getStatus();
        boolean active = status == SolarStatus.ACTIVE;

        // Heliostat Deep-Space Viewport card
        int cardX = x + 37;
        int cardY = y + 27;
        int cardW = 163;
        int cardH = 62;
        graphics.fill(cardX, cardY, cardX + cardW, cardY + cardH, 0xFF03060E);

        // Real deep-space starry nebula backdrop
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, active ? 0.92f : 0.45f);
        graphics.blit(TEX_SPACE_BG, cardX + 1, cardY + 1, cardW - 2, cardH - 2, 0.0f, 0.0f, 256, 128, 256, 128);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        // Subtle cyan HUD grid over space backdrop
        for (int gx = cardX + 16; gx < cardX + cardW; gx += 16) {
            graphics.fill(gx, cardY + 1, gx + 1, cardY + cardH - 1, 0x1038BDF8);
        }
        drawThinBorder(graphics, cardX, cardY, cardW, cardH, active ? (0xBB000000 | accentRgb) : 0xFF283447);
        drawTechBrackets(graphics, cardX, cardY, cardW, cardH, 5, active ? 0xFFFFD166 : 0xFF64748B);

        // Left orbital viewport displaying the REAL blazing Sun photo (or darkened eclipse when blocked)
        int sunX = cardX + 5;
        int sunY = cardY + 4;
        int sunSize = 54;
        if (active) {
            // Subtle warm golden corona halo behind frame
            graphics.fill(sunX - 1, sunY - 1, sunX + sunSize + 1, sunY + sunSize + 1, 0x55FF8800);
        }
        graphics.blit(active ? TEX_SUN_ACTIVE : TEX_SUN_BLOCKED,
                sunX, sunY, sunSize, sunSize,
                0.0f, 0.0f, 128, 128, 128, 128);
        drawThinBorder(graphics, sunX, sunY, sunSize, sunSize, active ? 0xCCFFB703 : 0xFF334155);
        drawTechBrackets(graphics, sunX, sunY, sunSize, sunSize, 6, active ? 0xFFFFF3B0 : 0xFFEF4444);

        // Right frosted dark-glass telemetry HUD
        int hudX = cardX + 64;
        int hudY = cardY + 5;
        int hudW = 94;
        int hudH = 52;
        graphics.fillGradient(hudX, hudY, hudX + hudW, hudY + hudH, 0xD2060B16, 0xE2040710);
        drawThinBorder(graphics, hudX, hudY, hudW, hudH, active ? 0x77000000 | accentRgb : 0x55EF4444);

        // Pulsing status LED + status text
        int ledCol = active ? 0xFF22C55E : 0xFFEF4444;
        int lx = hudX + 6;
        int ly = hudY + 8;
        graphics.fill(lx - 1, ly - 1, lx + 5, ly + 5, 0x44000000 | (ledCol & 0x00FFFFFF));
        graphics.fill(lx, ly, lx + 4, ly + 4, ledCol);

        Component statusText = Component.translatable("gui.simpyadditions.solar.status." + status.getKey());
        drawScaledLeftText(graphics, statusText, hudX + 14, hudY + 6, hudW - 18,
                active ? 0xFF4ADE80 : 0xFFF87171, true);

        // Live FE/t generation readout
        Component outputText = Component.translatable(
                "gui.simpyadditions.solar.output",
                EnergyFormat.exact(this.menu.getCurrentOutput())
        );
        drawScaledLeftText(graphics, outputText, hudX + 6, hudY + 19, hudW - 12,
                active ? 0xFFFFD166 : COLOR_TEXT_DIM, true);

        // Compact stored / max FE line
        int stored = this.menu.getEnergyStored();
        int max = this.menu.getMaxEnergyStored();
        int pct = max > 0 ? Math.round((stored * 100.0f) / max) : 0;
        Component bufferText = Component.literal(
                EnergyFormat.compact(stored) + " / " + EnergyFormat.compact(max) + " FE"
        );
        drawScaledLeftText(graphics, bufferText, hudX + 6, hudY + 31, hudW - 12, COLOR_TEXT_SECONDARY, false);

        // Sleek horizontal buffer bar + percent
        int barX = hudX + 6;
        int barY = hudY + 42;
        int barW = hudW - 32;
        graphics.fill(barX, barY, barX + barW, barY + 4, 0xFF111827);
        int fill = Math.round(barW * (pct / 100.0f));
        if (fill > 0) {
            graphics.fillGradient(barX, barY, barX + fill, barY + 4, 0xFFFFB703, accent);
        }
        drawScaledLeftText(graphics, Component.literal(pct + "%"),
                barX + barW + 4, hudY + 40, 22, COLOR_TEXT_PRIMARY, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        int barX = this.leftPos + ENERGY_X;
        int barY = this.topPos + ENERGY_Y;
        if (isMouseOverArea(mouseX, mouseY, barX - 2, barY - 2, ENERGY_W + 4, ENERGY_H + 4)) {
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
