package com.simpy.simpyadditions.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.simpy.simpyadditions.SimpyAdditions;
import com.simpy.simpyadditions.menu.CoalGeneratorMenu;
import com.simpy.simpyadditions.util.EnergyFormat;
import com.simpy.simpyadditions.util.MachineTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import java.util.Locale;

/**
 * Futuristic GUI Screen for all 5 tiers of Coal Generators.
 * Uses real photographic blazing fire ({@code fire_active.png} / {@code fire_banner.png})
 * and a real plasma-lightning FE gauge inside a holographic dark-glass combustion chamber.
 */
public class CoalGeneratorScreen extends BaseMachineScreen<CoalGeneratorMenu> {
    private static final ResourceLocation TEX_FIRE_ACTIVE = SimpyAdditions.id("textures/gui/fire_active.png");
    private static final ResourceLocation TEX_FIRE_IDLE = SimpyAdditions.id("textures/gui/fire_idle.png");
    private static final ResourceLocation TEX_FIRE_BANNER = SimpyAdditions.id("textures/gui/fire_banner.png");

    private static final int ENERGY_X = 12;
    private static final int ENERGY_Y = 27;
    private static final int ENERGY_W = 18;
    private static final int ENERGY_H = 62;

    private static final int FIRE_X = 43;
    private static final int FIRE_Y = 32;
    private static final int FIRE_W = 48;
    private static final int FIRE_H = 52;

    public CoalGeneratorScreen(CoalGeneratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 212, 182);
        this.inventoryLabelX = CoalGeneratorMenu.PLAYER_INV_X;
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
        boolean burning = this.menu.isBurning();

        drawFuturisticPanel(graphics, x, y, this.imageWidth, this.imageHeight, y + 91);
        drawPlayerInventorySlots(graphics,
                x + CoalGeneratorMenu.PLAYER_INV_X,
                y + CoalGeneratorMenu.PLAYER_INV_Y,
                y + CoalGeneratorMenu.HOTBAR_Y);

        // Left real-photo plasma lightning FE bar
        drawPlasmaEnergyBar(graphics, x + ENERGY_X, y + ENERGY_Y, ENERGY_W, ENERGY_H,
                this.menu.getEnergyStored(), this.menu.getMaxEnergyStored());

        // Main Combustion Chamber card with subtle real-fire atmospheric banner backdrop
        int chX = x + 37;
        int chY = y + 27;
        int chW = 163;
        int chH = 62;
        graphics.fill(chX, chY, chX + chW, chY + chH, 0xFF05070D);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, burning ? 0.85f : 0.28f);
        graphics.blit(TEX_FIRE_BANNER, chX + 1, chY + 1, chW - 2, chH - 2, 0.0f, 0.0f, 256, 96, 256, 96);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        drawThinBorder(graphics, chX, chY, chW, chH, burning ? 0xAAFF7A18 : 0x662B3A4F);
        drawTechBrackets(graphics, chX, chY, chW, chH, 5, accent);

        // Real blazing fire viewport on left of chamber
        int fx = x + FIRE_X;
        int fy = y + FIRE_Y;
        graphics.fill(fx - 1, fy - 1, fx + FIRE_W + 1, fy + FIRE_H + 1, 0xFF020306);

        // Dimmed smoldering base photo
        graphics.blit(TEX_FIRE_IDLE, fx, fy, FIRE_W, FIRE_H, 0.0f, 0.0f, 128, 128, 128, 128);

        // Live blazing real fire revealed bottom-up by burnProgress
        float progress = this.menu.getBurnProgress();
        if (burning && progress > 0.0f) {
            int litH = Math.max(4, Math.round(FIRE_H * progress));
            int litTop = fy + FIRE_H - litH;
            graphics.enableScissor(fx, litTop, fx + FIRE_W, fy + FIRE_H);
            float flicker = 0.90f + 0.10f * (float) Math.sin((System.currentTimeMillis() % 450L) * Math.PI * 2.0 / 450.0);
            RenderSystem.setShaderColor(1.0f, flicker, flicker * 0.96f, 1.0f);
            graphics.blit(TEX_FIRE_ACTIVE, fx, fy, FIRE_W, FIRE_H, 0.0f, 0.0f, 128, 128, 128, 128);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            graphics.disableScissor();

            // Subtle warm ember bottom glow
            graphics.fillGradient(fx, fy + FIRE_H - 10, fx + FIRE_W, fy + FIRE_H, 0x00FF6B00, 0x44FFAA00);
        }
        drawThinBorder(graphics, fx - 1, fy - 1, FIRE_W + 2, FIRE_H + 2, burning ? 0xCCFF8800 : 0xFF283447);
        drawTechBrackets(graphics, fx - 1, fy - 1, FIRE_W + 2, FIRE_H + 2, 4, burning ? 0xFFFFD166 : 0xFF475569);

        // Center glowing fuel slot with micro-label
        int slotX = x + CoalGeneratorMenu.FUEL_SLOT_X;
        int slotY = y + CoalGeneratorMenu.FUEL_SLOT_Y;
        drawScaledCenteredText(graphics, Component.translatable("gui.simpyadditions.fuel_label"),
                slotX + 8, slotY - 12, 30, 0xFFD6E0F0, true);
        if (burning) {
            graphics.fill(slotX - 2, slotY - 2, slotX + 18, slotY + 18, 0x44FF7A00);
        }
        drawHoloSlot(graphics, slotX, slotY, burning ? 0xFFFF9E00 : (0xAA000000 | accentRgb));

        // Right frosted dark-glass telemetry card
        int infoX = x + 125;
        int infoY = y + 32;
        int infoW = 69;
        int infoH = 52;
        graphics.fillGradient(infoX, infoY, infoX + infoW, infoY + infoH, 0xD8060A14, 0xE604070E);
        drawThinBorder(graphics, infoX, infoY, infoW, infoH, 0x66000000 | accentRgb);

        int liveOutput = burning ? getTier().getCoalFePerTick() : 0;
        graphics.drawString(this.font,
                Component.translatable("gui.simpyadditions.output_label"),
                infoX + 5, infoY + 4, COLOR_TEXT_SECONDARY, false);
        drawScaledLeftText(graphics,
                Component.literal(EnergyFormat.compact(liveOutput) + " FE/t"),
                infoX + 5, infoY + 14, infoW - 10, burning ? 0xFFFFD166 : COLOR_TEXT_DIM, true);

        Component effVal = Component.literal(String.format(Locale.US, "%.1fx", getTier().getCoalEfficiency()));
        int effW = this.font.width(effVal);
        drawScaledLeftText(graphics,
                Component.translatable("gui.simpyadditions.efficiency_label"),
                infoX + 5, infoY + 26, infoW - 13 - effW, COLOR_TEXT_SECONDARY, false);
        graphics.drawString(this.font, effVal, infoX + infoW - 5 - effW, infoY + 26, 0xFF4ADE80, true);

        // Horizontal compact buffer charge bar + percent
        int stored = this.menu.getEnergyStored();
        int max = this.menu.getMaxEnergyStored();
        int pct = max > 0 ? Math.round((stored * 100.0f) / max) : 0;
        int barX = infoX + 5;
        int barY = infoY + 41;
        int barW = infoW - 28;
        graphics.fill(barX, barY, barX + barW, barY + 4, 0xFF111827);
        int fill = Math.round(barW * (pct / 100.0f));
        if (fill > 0) {
            graphics.fillGradient(barX, barY, barX + fill, barY + 4, 0xFFFF9E00, accent);
        }
        drawScaledLeftText(graphics, Component.literal(pct + "%"),
                barX + barW + 3, infoY + 39, 20, COLOR_TEXT_PRIMARY, false);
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
            int rate = this.menu.isBurning() ? getTier().getCoalFePerTick() : 0;
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("tooltip.simpyadditions.energy_stored",
                                    EnergyFormat.exact(stored), EnergyFormat.exact(max))
                            .withStyle(ChatFormatting.WHITE),
                    Component.translatable("tooltip.simpyadditions.energy_generation",
                                    EnergyFormat.exact(rate))
                            .withStyle(ChatFormatting.YELLOW)
            ), mouseX, mouseY);
        } else if (isMouseOverArea(mouseX, mouseY, this.leftPos + FIRE_X, this.topPos + FIRE_Y, FIRE_W, FIRE_H)) {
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
