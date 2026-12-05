package com.nightmare.simplyadditions.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.blockentity.SolarPanelBlockEntity.SolarStatus;
import com.nightmare.simplyadditions.menu.SolarPanelMenu;
import com.nightmare.simplyadditions.util.EnergyFormat;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

/**
 * Vanilla-styled GUI Screen for all 5 tiers of Solar Panels,
 * displaying the real blazing sun photo (or dark eclipse when blocked) inside classic MC framing.
 */
public class SolarPanelScreen extends BaseMachineScreen<SolarPanelMenu> {
    private static final ResourceLocation TEX_SUN_ACTIVE = SimplyAdditions.id("textures/gui/sun_active.png");
    private static final ResourceLocation TEX_SUN_BLOCKED = SimplyAdditions.id("textures/gui/sun_blocked.png");

    private static final int ENERGY_X = 12;
    private static final int ENERGY_Y = 28;
    private static final int ENERGY_W = 18;
    private static final int ENERGY_H = 60;

    public SolarPanelScreen(SolarPanelMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 212, 182);
        this.inventoryLabelX = SolarPanelMenu.PLAYER_INV_X;
        this.inventoryLabelY = 93;
    }

    @Override
    protected MachineTier getTier() {
        return this.menu.getTier();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        drawVanillaPanel(graphics, x, y, this.imageWidth, this.imageHeight);
        drawPlayerInventorySlots(graphics,
                x + SolarPanelMenu.PLAYER_INV_X,
                y + SolarPanelMenu.PLAYER_INV_Y,
                y + SolarPanelMenu.HOTBAR_Y);

        // Left vanilla-beveled real-photo plasma-lightning FE bar
        drawPlasmaEnergyBar(graphics, x + ENERGY_X, y + ENERGY_Y, ENERGY_W, ENERGY_H,
                this.menu.getEnergyStored(), this.menu.getMaxEnergyStored());

        SolarStatus status = this.menu.getStatus();
        boolean active = status == SolarStatus.ACTIVE;

        // Soft vanilla recessed container card
        int cardX = x + 37;
        int cardY = y + 27;
        int cardW = 163;
        int cardH = 62;
        drawVanillaInset(graphics, cardX, cardY, cardW, cardH);

        // Deep vanilla-beveled photo viewport for the real blazing Sun (or eclipse when blocked)
        int sunX = cardX + 5;
        int sunY = cardY + 4;
        int sunSize = 54;
        drawPhotoFrame(graphics, sunX, sunY, sunSize, sunSize);
        RenderSystem.enableBlend();
        graphics.blit(active ? TEX_SUN_ACTIVE : TEX_SUN_BLOCKED,
                sunX, sunY, sunSize, sunSize,
                0.0f, 0.0f, 128, 128, 128, 128);

        // Right telemetry section on crisp vanilla gray background
        int hudX = cardX + 64;
        int hudY = cardY + 5;
        int hudW = 94;
        int hudH = 52;
        drawVanillaInset(graphics, hudX, hudY, hudW, hudH);

        // Status indicator dot + label
        int ledCol = active ? 0xFF16A34A : 0xFFDC2626;
        int lx = hudX + 6;
        int ly = hudY + 8;
        graphics.fill(lx - 1, ly - 1, lx + 5, ly + 5, VANILLA_DARK_SHADOW);
        graphics.fill(lx, ly, lx + 4, ly + 4, ledCol);

        Component statusText = Component.translatable("gui.simplyadditions.solar.status." + status.getKey());
        drawScaledLeftText(graphics, statusText, hudX + 14, hudY + 6, hudW - 18,
                active ? COLOR_TEXT_GREEN : COLOR_TEXT_RED, false);

        // Live FE/t generation readout
        Component outputText = Component.translatable(
                "gui.simplyadditions.solar.output",
                EnergyFormat.exact(this.menu.getCurrentOutput())
        );
        drawScaledLeftText(graphics, outputText, hudX + 6, hudY + 19, hudW - 12,
                active ? COLOR_TEXT_AMBER : COLOR_TEXT_SECONDARY, false);

        // Stored / max FE line
        int stored = this.menu.getEnergyStored();
        int max = this.menu.getMaxEnergyStored();
        float ratio = max > 0 ? (float) stored / max : 0.0f;
        int pct = Math.round(ratio * 100.0f);
        Component bufferText = Component.literal(
                EnergyFormat.compact(stored) + " / " + EnergyFormat.compact(max) + " FE"
        );
        drawScaledLeftText(graphics, bufferText, hudX + 6, hudY + 31, hudW - 12, COLOR_TEXT_PRIMARY, false);

        // Classic vanilla-beveled horizontal buffer bar + percent
        int barX = hudX + 6;
        int barY = hudY + 41;
        int barW = hudW - 33;
        drawVanillaHorizontalBar(graphics, barX, barY, barW, 6, ratio, 0xFFF59E0B, 0xFFEA580C);
        drawScaledLeftText(graphics, Component.literal(pct + "%"),
                barX + barW + 4, hudY + 40, 23, COLOR_TEXT_PRIMARY, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        int barX = this.leftPos + ENERGY_X;
        int barY = this.topPos + ENERGY_Y;
        if (isMouseOverArea(mouseX, mouseY, barX - 1, barY - 1, ENERGY_W + 2, ENERGY_H + 2)) {
            int stored = this.menu.getEnergyStored();
            int max = this.menu.getMaxEnergyStored();
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("tooltip.simplyadditions.energy_stored",
                                    EnergyFormat.exact(stored), EnergyFormat.exact(max))
                            .withStyle(ChatFormatting.WHITE),
                    Component.translatable("tooltip.simplyadditions.energy_generation",
                                    EnergyFormat.exact(this.menu.getCurrentOutput()))
                            .withStyle(ChatFormatting.YELLOW)
            ), mouseX, mouseY);
        }
    }
}
