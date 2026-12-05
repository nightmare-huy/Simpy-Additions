package com.nightmare.simplyadditions.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Classic Vanilla Minecraft style GUI base screen ({@code #C6C6C6} beveled panel,
 * {@code #8B8B8B} recessed inventory slots, {@code #404040} labels) paired with
 * real-photo recessed viewports (sun, fire, sprout, and plasma-lightning FE bar).
 */
public abstract class BaseMachineScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected static final ResourceLocation TEX_PLASMA_ENERGY = SimplyAdditions.id("textures/gui/plasma_energy.png");

    // Authentic Vanilla Minecraft GUI palette
    protected static final int VANILLA_BG = 0xFFC6C6C6;
    protected static final int VANILLA_INSET_BG = 0xFFB8B8B8;
    protected static final int VANILLA_HIGHLIGHT = 0xFFFFFFFF;
    protected static final int VANILLA_SHADOW = 0xFF555555;
    protected static final int VANILLA_DARK_SHADOW = 0xFF373737;
    protected static final int VANILLA_BORDER = 0xFF000000;
    protected static final int VANILLA_SLOT_BG = 0xFF8B8B8B;

    // Crisp high-contrast text colors for light vanilla #C6C6C6 / #B8B8B8 background
    protected static final int COLOR_TEXT_PRIMARY = 0xFF404040;
    protected static final int COLOR_TEXT_SECONDARY = 0xFF555555;
    protected static final int COLOR_TEXT_GREEN = 0xFF157347;
    protected static final int COLOR_TEXT_RED = 0xFFB02A37;
    protected static final int COLOR_TEXT_AMBER = 0xFF9A3412;

    protected BaseMachineScreen(T menu, Inventory playerInventory, Component title, int width, int height) {
        super(menu, playerInventory, title);
        this.imageWidth = width;
        this.imageHeight = height;
    }

    protected abstract MachineTier getTier();

    protected String getBadgeText() {
        return "T" + getTier().getLevel();
    }

    protected int getBadgeColor() {
        return getTier().getAccentColor();
    }

    /**
     * Draws an authentic rounded-corner Vanilla Minecraft container window ({@code #C6C6C6})
     * with classic white top/left bevel, dark gray bottom/right bevel, and a small tier badge.
     */
    protected void drawVanillaPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        // Outer rounded 1px black border (skipping the 4 exact corner pixels like vanilla)
        graphics.fill(x + 2, y, x + width - 2, y + 1, VANILLA_BORDER);
        graphics.fill(x + 2, y + height - 1, x + width - 2, y + height, VANILLA_BORDER);
        graphics.fill(x, y + 2, x + 1, y + height - 2, VANILLA_BORDER);
        graphics.fill(x + width - 1, y + 2, x + width, y + height - 2, VANILLA_BORDER);
        // Diagonal black corner pixels
        graphics.fill(x + 1, y + 1, x + 2, y + 2, VANILLA_BORDER);
        graphics.fill(x + width - 2, y + 1, x + width - 1, y + 2, VANILLA_BORDER);
        graphics.fill(x + 1, y + height - 2, x + 2, y + height - 1, VANILLA_BORDER);
        graphics.fill(x + width - 2, y + height - 2, x + width - 1, y + height - 1, VANILLA_BORDER);

        // Main light-gray vanilla panel fill
        graphics.fill(x + 1, y + 2, x + width - 1, y + height - 2, VANILLA_BG);
        graphics.fill(x + 2, y + 1, x + width - 2, y + height - 1, VANILLA_BG);

        // Classic 2px top & left white highlight bevel
        graphics.fill(x + 2, y + 1, x + width - 3, y + 3, VANILLA_HIGHLIGHT);
        graphics.fill(x + 1, y + 2, x + 3, y + height - 3, VANILLA_HIGHLIGHT);
        graphics.fill(x + 3, y + 3, x + 4, y + 4, VANILLA_HIGHLIGHT);

        // Classic 2px bottom & right dark gray shadow bevel
        graphics.fill(x + 3, y + height - 3, x + width - 2, y + height - 1, VANILLA_SHADOW);
        graphics.fill(x + width - 3, y + 3, x + width - 1, y + height - 2, VANILLA_SHADOW);
        graphics.fill(x + width - 4, y + height - 4, x + width - 3, y + height - 3, VANILLA_SHADOW);

        // Classic neutral transition pixels at top-right and bottom-left inner corners
        graphics.fill(x + width - 3, y + 1, x + width - 2, y + 3, VANILLA_BG);
        graphics.fill(x + width - 2, y + 2, x + width - 1, y + 3, VANILLA_BG);
        graphics.fill(x + 1, y + height - 3, x + 3, y + height - 2, VANILLA_BG);
        graphics.fill(x + 2, y + height - 2, x + 3, y + height - 1, VANILLA_BG);

        // Subtle recessed divider below title bar
        graphics.fill(x + 8, y + 20, x + width - 8, y + 21, 0xFF9E9E9E);
        graphics.fill(x + 8, y + 21, x + width - 8, y + 22, 0xFFE2E2E2);

        // Compact classic tier badge ("T1".."T5" / custom) on left of header
        int accent = getBadgeColor();
        int bx = x + 8;
        int by = y + 6;
        int bw = 18;
        int bh = 11;
        graphics.fill(bx, by, bx + bw, by + 1, VANILLA_DARK_SHADOW);
        graphics.fill(bx, by, bx + 1, by + bh, VANILLA_DARK_SHADOW);
        graphics.fill(bx, by + bh - 1, bx + bw, by + bh, VANILLA_HIGHLIGHT);
        graphics.fill(bx + bw - 1, by, bx + bw, by + bh, VANILLA_HIGHLIGHT);
        graphics.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, 0xFF3A3A3A);
        graphics.drawCenteredString(this.font, getBadgeText(), bx + bw / 2, by + 2, accent);
    }

    /**
     * Draws a soft vanilla recessed info box ({@code #B8B8B8} with {@code #555555} / {@code #FFFFFF} bevel).
     */
    protected void drawVanillaInset(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, VANILLA_INSET_BG);
        graphics.fill(x, y, x + width - 1, y + 1, VANILLA_SHADOW);
        graphics.fill(x, y, x + 1, y + height - 1, VANILLA_SHADOW);
        graphics.fill(x + 1, y + height - 1, x + width, y + height, VANILLA_HIGHLIGHT);
        graphics.fill(x + width - 1, y + 1, x + width, y + height, VANILLA_HIGHLIGHT);
    }

    /**
     * Draws a deep recessed vanilla frame (same bevel as inventory slots) around a real-photo viewport.
     */
    protected void drawPhotoFrame(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF141414);
        graphics.fill(x - 1, y - 1, x + width, y, VANILLA_DARK_SHADOW);
        graphics.fill(x - 1, y - 1, x, y + height, VANILLA_DARK_SHADOW);
        graphics.fill(x, y + height, x + width + 1, y + height + 1, VANILLA_HIGHLIGHT);
        graphics.fill(x + width, y, x + width + 1, y + height + 1, VANILLA_HIGHLIGHT);
        graphics.fill(x + width, y - 1, x + width + 1, y, VANILLA_SLOT_BG);
        graphics.fill(x - 1, y + height, x, y + height + 1, VANILLA_SLOT_BG);
    }

    /**
     * Draws an authentic 18x18 Vanilla Minecraft item slot centered on {@code (slotX, slotY)}.
     */
    protected void drawVanillaSlot(GuiGraphics graphics, int slotX, int slotY) {
        int x = slotX - 1;
        int y = slotY - 1;
        graphics.fill(x, y, x + 18, y + 18, VANILLA_SLOT_BG);
        graphics.fill(x, y, x + 17, y + 1, VANILLA_DARK_SHADOW);
        graphics.fill(x, y, x + 1, y + 17, VANILLA_DARK_SHADOW);
        graphics.fill(x + 1, y + 17, x + 18, y + 18, VANILLA_HIGHLIGHT);
        graphics.fill(x + 17, y + 1, x + 18, y + 18, VANILLA_HIGHLIGHT);
    }

    protected void drawPlayerInventorySlots(GuiGraphics graphics, int startX, int invY, int hotbarY) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawVanillaSlot(graphics, startX + col * 18, invY + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawVanillaSlot(graphics, startX + col * 18, hotbarY);
        }
    }

    /**
     * Draws a vanilla-beveled recessed vertical FE energy bar filled with our real
     * electric plasma-lightning photograph ({@code plasma_energy.png}).
     */
    protected void drawPlasmaEnergyBar(GuiGraphics graphics, int x, int y, int width, int height, int stored, int capacity) {
        double ratio = (capacity > 0 && stored > 0) ? Math.max(0.0, Math.min(1.0, (double) stored / capacity)) : 0.0;
        drawPlasmaEnergyBarRatio(graphics, x, y, width, height, ratio);
    }

    /**
     * Overflow-safe ratio overload for 64-bit {@code long} FE buffers (up to 2G+ FE).
     */
    protected void drawPlasmaEnergyBarRatio(GuiGraphics graphics, int x, int y, int width, int height, double ratio) {
        drawPhotoFrame(graphics, x, y, width, height);
        graphics.fill(x, y, x + width, y + height, 0xFF2B2B2B);

        if (ratio > 0.0) {
            double clamped = Math.max(0.0, Math.min(1.0, ratio));
            int filledHeight = Math.max(2, (int) Math.round(height * clamped));
            int top = y + height - filledHeight;

            graphics.enableScissor(x, top, x + width, y + height);
            RenderSystem.enableBlend();
            float flicker = 0.93f + 0.07f * (float) Math.sin((System.currentTimeMillis() % 900L) * Math.PI * 2.0 / 900.0);
            RenderSystem.setShaderColor(1.0f, flicker, flicker, 1.0f);
            graphics.blit(TEX_PLASMA_ENERGY, x, y, width, height, 0.0f, 0.0f, 64, 256, 64, 256);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            // Soft glass shine on left inner edge
            graphics.fill(x + 1, top, x + 3, y + height, 0x33FFFFFF);
            graphics.disableScissor();

            // Crisp bright meniscus line at energy level
            graphics.fill(x, top, x + width, Math.min(top + 1, y + height), 0xFFFFF3B0);
        }

        // Subtle measurement ticks
        for (int i = 1; i < 8; i++) {
            int tickY = y + (height * i) / 8;
            int tickLen = (i % 2 == 0) ? 4 : 2;
            graphics.fill(x, tickY, x + tickLen, tickY + 1, 0x66000000);
            graphics.fill(x + width - tickLen, tickY, x + width, tickY + 1, 0x66000000);
        }
    }

    /**
     * Draws a sleek vanilla-beveled horizontal bar with solid/gradient fill.
     */
    protected void drawVanillaHorizontalBar(GuiGraphics graphics, int x, int y, int width, int height, float ratio, int colorLeft, int colorRight) {
        graphics.fill(x, y, x + width, y + height, 0xFF3A3A3A);
        graphics.fill(x, y, x + width - 1, y + 1, VANILLA_DARK_SHADOW);
        graphics.fill(x, y, x + 1, y + height - 1, VANILLA_DARK_SHADOW);
        graphics.fill(x + 1, y + height - 1, x + width, y + height, VANILLA_HIGHLIGHT);
        graphics.fill(x + width - 1, y + 1, x + width, y + height, VANILLA_HIGHLIGHT);

        int innerW = Math.max(0, width - 2);
        int fill = Math.round(innerW * Math.max(0.0f, Math.min(1.0f, ratio)));
        if (fill > 0) {
            graphics.fillGradient(x + 1, y + 1, x + 1 + fill, y + height - 1, colorLeft, colorRight);
        }
    }

    protected void drawScaledCenteredText(GuiGraphics graphics, Component text, int centerX, int y, int maxWidth, int color, boolean shadow) {
        int rawW = this.font.width(text);
        if (rawW > maxWidth && rawW > 0) {
            float scale = (float) maxWidth / rawW;
            graphics.pose().pushPose();
            graphics.pose().translate(centerX, y + (this.font.lineHeight * (1.0f - scale)) / 2.0f, 0.0f);
            graphics.pose().scale(scale, scale, 1.0f);
            graphics.drawString(this.font, text, -rawW / 2, 0, color, shadow);
            graphics.pose().popPose();
        } else {
            graphics.drawString(this.font, text, centerX - rawW / 2, y, color, shadow);
        }
    }

    protected void drawScaledLeftText(GuiGraphics graphics, Component text, int x, int y, int maxWidth, int color, boolean shadow) {
        int rawW = this.font.width(text);
        if (rawW > maxWidth && rawW > 0) {
            float scale = (float) maxWidth / rawW;
            graphics.pose().pushPose();
            graphics.pose().translate(x, y + (this.font.lineHeight * (1.0f - scale)) / 2.0f, 0.0f);
            graphics.pose().scale(scale, scale, 1.0f);
            graphics.drawString(this.font, text, 0, 0, color, shadow);
            graphics.pose().popPose();
        } else {
            graphics.drawString(this.font, text, x, y, color, shadow);
        }
    }

    protected boolean isMouseOverArea(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Classic vanilla #404040 text (no drop shadow), neatly shifted clear of the T-badge
        int maxTitleWidth = this.imageWidth - 44;
        drawScaledCenteredText(graphics, this.title, this.imageWidth / 2 + 8, 8, maxTitleWidth, COLOR_TEXT_PRIMARY, false);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, COLOR_TEXT_PRIMARY, false);
    }
}
