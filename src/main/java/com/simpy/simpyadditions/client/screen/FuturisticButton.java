package com.simpy.simpyadditions.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * Custom sci-fi holographic glass button with tier-colored neon corner ticks,
 * hover glow, optional status LED indicator, and automatic text scaling.
 */
public class FuturisticButton extends Button {
    private final int accentColor;
    private int ledColor = 0;

    public FuturisticButton(int x, int y, int width, int height, Component message, int accentColor, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.accentColor = accentColor;
    }

    /**
     * Sets an optional glowing ARGB status LED rendered on the left side of the button.
     * Pass {@code 0} to hide the LED.
     */
    public void setLedColor(int argb) {
        this.ledColor = argb;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = this.getX();
        int y = this.getY();
        int w = this.getWidth();
        int h = this.getHeight();
        boolean hovered = this.active && this.isHoveredOrFocused();

        int rgb = this.accentColor & 0x00FFFFFF;

        // Outer subtle glow on hover
        if (hovered) {
            graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0x38000000 | rgb);
        }

        // Dark cyber-glass body gradient
        int bgTop = !this.active ? 0xCC0A0E17 : (hovered ? (0xEE132033) : 0xDD0C1422);
        int bgBot = !this.active ? 0xCC06090F : (hovered ? (0xEE0B1424) : 0xDD070C16);
        graphics.fillGradient(x, y, x + w, y + h, bgTop, bgBot);

        // Soft tier wash along top inner edge
        int washAlpha = !this.active ? 0x10 : (hovered ? 0x42 : 0x22);
        graphics.fillGradient(x + 1, y + 1, x + w - 1, y + h / 2, (washAlpha << 24) | rgb, 0x00000000 | rgb);

        // Crisp border frame
        int borderCol = !this.active ? 0xFF1F2A3A : (hovered ? (0xFF000000 | rgb) : (0xAA000000 | rgb));
        graphics.fill(x, y, x + w, y + 1, borderCol);
        graphics.fill(x, y + h - 1, x + w, y + h, borderCol);
        graphics.fill(x, y, x + 1, y + h, borderCol);
        graphics.fill(x + w - 1, y, x + w, y + h, borderCol);

        // Bright L-shaped sci-fi corner ticks
        int tickCol = !this.active ? 0xFF2D3A4E : (hovered ? 0xFFFFFFFF : (0xFF000000 | rgb));
        int tick = Math.min(3, Math.min(w, h) / 3);
        graphics.fill(x, y, x + tick, y + 1, tickCol);
        graphics.fill(x, y, x + 1, y + tick, tickCol);
        graphics.fill(x + w - tick, y, x + w, y + 1, tickCol);
        graphics.fill(x + w - 1, y, x + w, y + tick, tickCol);
        graphics.fill(x, y + h - 1, x + tick, y + h, tickCol);
        graphics.fill(x, y + h - tick, x + 1, y + h, tickCol);
        graphics.fill(x + w - tick, y + h - 1, x + w, y + h, tickCol);
        graphics.fill(x + w - 1, y + h - tick, x + w, y + h, tickCol);

        // Optional status LED dot on left
        int textLeftOffset = 0;
        if (this.ledColor != 0 && w >= 40) {
            int lx = x + 6;
            int ly = y + (h - 4) / 2;
            int ledRgb = this.ledColor & 0x00FFFFFF;
            graphics.fill(lx - 1, ly - 1, lx + 5, ly + 5, 0x55000000 | ledRgb);
            graphics.fill(lx, ly, lx + 4, ly + 4, 0xFF000000 | ledRgb);
            graphics.fill(lx + 1, ly + 1, lx + 2, ly + 2, 0xCCFFFFFF);
            textLeftOffset = 9;
        }

        // Centered auto-scaled label
        Font font = Minecraft.getInstance().font;
        Component label = this.getMessage();
        int rawW = font.width(label);
        int availW = Math.max(8, w - 8 - textLeftOffset);
        int textColor = !this.active ? 0xFF566378 : (hovered ? 0xFFFFFFFF : 0xFFE6F0FF);
        float centerX = x + textLeftOffset + (w - textLeftOffset) / 2.0f;

        if (rawW > availW && rawW > 0) {
            float scale = (float) availW / rawW;
            graphics.pose().pushPose();
            graphics.pose().translate(centerX, y + (h - font.lineHeight * scale) / 2.0f, 0.0f);
            graphics.pose().scale(scale, scale, 1.0f);
            graphics.drawString(font, label, -rawW / 2, 0, textColor, true);
            graphics.pose().popPose();
        } else {
            graphics.drawString(font, label, Math.round(centerX - rawW / 2.0f), y + (h - font.lineHeight) / 2 + 1, textColor, true);
        }
    }
}
