package com.nightmare.simplyadditions.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.menu.CoalGeneratorMenu;
import com.nightmare.simplyadditions.util.EnergyFormat;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;
import java.util.Locale;

/**
 * Vanilla-styled GUI Screen for all 5 tiers of Coal Generators,
 * pairing the classic light-gray MC window with real blazing fire & plasma-lightning FE photos.
 */
public class CoalGeneratorScreen extends BaseMachineScreen<CoalGeneratorMenu> {
    private static final ResourceLocation TEX_FIRE_ACTIVE = SimplyAdditions.id("textures/gui/fire_active.png");
    private static final ResourceLocation TEX_FIRE_IDLE = SimplyAdditions.id("textures/gui/fire_idle.png");

    private static final int ENERGY_X = 12;
    private static final int ENERGY_Y = 28;
    private static final int ENERGY_W = 18;
    private static final int ENERGY_H = 60;

    private static final int FIRE_X = 43;
    private static final int FIRE_Y = 32;
    private static final int FIRE_W = 48;
    private static final int FIRE_H = 52;

    public CoalGeneratorScreen(CoalGeneratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 212, 182);
        this.inventoryLabelX = CoalGeneratorMenu.PLAYER_INV_X;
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
        boolean burning = this.menu.isBurning();

        drawVanillaPanel(graphics, x, y, this.imageWidth, this.imageHeight);
        drawPlayerInventorySlots(graphics,
                x + CoalGeneratorMenu.PLAYER_INV_X,
                y + CoalGeneratorMenu.PLAYER_INV_Y,
                y + CoalGeneratorMenu.HOTBAR_Y);

        // Left vanilla-beveled real-photo plasma-lightning FE bar
        drawPlasmaEnergyBar(graphics, x + ENERGY_X, y + ENERGY_Y, ENERGY_W, ENERGY_H,
                this.menu.getEnergyStored(), this.menu.getMaxEnergyStored());

        // Main vanilla soft-recessed machine area
        drawVanillaInset(graphics, x + 37, y + 27, 163, 62);

        // Real blazing fire viewport (classic deep recessed slot border)
        int fx = x + FIRE_X;
        int fy = y + FIRE_Y;
        drawPhotoFrame(graphics, fx, fy, FIRE_W, FIRE_H);

        RenderSystem.enableBlend();
        graphics.blit(TEX_FIRE_IDLE, fx, fy, FIRE_W, FIRE_H, 0.0f, 0.0f, 128, 128, 128, 128);

        float progress = this.menu.getBurnProgress();
        if (burning && progress > 0.0f) {
            int litH = Math.max(4, Math.round(FIRE_H * progress));
            int litTop = fy + FIRE_H - litH;
            graphics.enableScissor(fx, litTop, fx + FIRE_W, fy + FIRE_H);
            float flicker = 0.92f + 0.08f * (float) Math.sin((System.currentTimeMillis() % 450L) * Math.PI * 2.0 / 450.0);
            RenderSystem.setShaderColor(1.0f, flicker, flicker * 0.96f, 1.0f);
            graphics.blit(TEX_FIRE_ACTIVE, fx, fy, FIRE_W, FIRE_H, 0.0f, 0.0f, 128, 128, 128, 128);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            graphics.disableScissor();
        }

        // Classic vanilla fuel slot with crisp dark label above
        int slotX = x + CoalGeneratorMenu.FUEL_SLOT_X;
        int slotY = y + CoalGeneratorMenu.FUEL_SLOT_Y;
        drawScaledCenteredText(graphics, Component.translatable("gui.simplyadditions.fuel_label"),
                slotX + 8, slotY - 12, 30, COLOR_TEXT_PRIMARY, false);
        drawVanillaSlot(graphics, slotX, slotY);

        // Right vanilla recessed telemetry panel
        int infoX = x + 125;
        int infoY = y + 32;
        int infoW = 69;
        int infoH = 52;
        drawVanillaInset(graphics, infoX, infoY, infoW, infoH);

        int liveOutput = burning ? getTier().getCoalFePerTick() : 0;
        graphics.drawString(this.font,
                Component.translatable("gui.simplyadditions.output_label"),
                infoX + 5, infoY + 4, COLOR_TEXT_SECONDARY, false);
        drawScaledLeftText(graphics,
                Component.literal(EnergyFormat.compact(liveOutput) + " FE/t"),
                infoX + 5, infoY + 14, infoW - 10, burning ? COLOR_TEXT_AMBER : COLOR_TEXT_SECONDARY, false);

        Component effVal = Component.literal(String.format(Locale.US, "%.1fx", getTier().getCoalEfficiency()));
        int effW = this.font.width(effVal);
        drawScaledLeftText(graphics,
                Component.translatable("gui.simplyadditions.efficiency_label"),
                infoX + 5, infoY + 26, infoW - 13 - effW, COLOR_TEXT_SECONDARY, false);
        graphics.drawString(this.font, effVal, infoX + infoW - 5 - effW, infoY + 26, COLOR_TEXT_GREEN, false);

        // Vanilla horizontal buffer bar + percent
        int stored = this.menu.getEnergyStored();
        int max = this.menu.getMaxEnergyStored();
        float ratio = max > 0 ? (float) stored / max : 0.0f;
        int pct = Math.round(ratio * 100.0f);
        int barX = infoX + 5;
        int barY = infoY + 40;
        int barW = infoW - 29;
        drawVanillaHorizontalBar(graphics, barX, barY, barW, 6, ratio, 0xFFFF9E00, 0xFFEA580C);
        drawScaledLeftText(graphics, Component.literal(pct + "%"),
                barX + barW + 3, infoY + 39, 21, COLOR_TEXT_PRIMARY, false);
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
            int rate = this.menu.isBurning() ? getTier().getCoalFePerTick() : 0;
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("tooltip.simplyadditions.energy_stored",
                                    EnergyFormat.exact(stored), EnergyFormat.exact(max))
                            .withStyle(ChatFormatting.WHITE),
                    Component.translatable("tooltip.simplyadditions.energy_generation",
                                    EnergyFormat.exact(rate))
                            .withStyle(ChatFormatting.YELLOW)
            ), mouseX, mouseY);
        } else if (isMouseOverArea(mouseX, mouseY, this.leftPos + FIRE_X, this.topPos + FIRE_Y, FIRE_W, FIRE_H)) {
            if (this.menu.isBurning()) {
                String sec = String.format(Locale.US, "%.1f", this.menu.getBurnTime() / 20.0);
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.translatable("tooltip.simplyadditions.burn_remaining", sec)
                                .withStyle(ChatFormatting.GOLD)
                ), mouseX, mouseY);
            } else {
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.translatable("tooltip.simplyadditions.idle")
                                .withStyle(ChatFormatting.GRAY)
                ), mouseX, mouseY);
            }
        }
    }
}
