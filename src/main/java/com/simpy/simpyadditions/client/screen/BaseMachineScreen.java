package com.simpy.simpyadditions.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.simpy.simpyadditions.SimpyAdditions;
import com.simpy.simpyadditions.util.MachineTier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Futuristic sci-fi HUD base screen with deep-space obsidian chassis, holographic micro-grid,
 * tier-colored neon corner brackets, and real-photo plasma-lightning FE energy bar.
 */
public abstract class BaseMachineScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected static final ResourceLocation TEX_SPACE_BG = SimpyAdditions.id("textures/gui/space_bg.png");
    protected static final ResourceLocation TEX_PLASMA_ENERGY = SimpyAdditions.id("textures/gui/plasma_energy.png");

    protected static final int COLOR_TEXT_PRIMARY = 0xFFF0F6FF;
    protected static final int COLOR_TEXT_SECONDARY = 0xFF8CA0BC;
    protected static final int COLOR_TEXT_DIM = 0xFF5D708C;

    protected BaseMachineScreen(T menu, Inventory playerInventory, Component title, int width, int height) {
        super(menu, playerInventory, title);
        this.imageWidth = width;
        this.imageHeight = height;
    }

    protected abstract MachineTier getTier();

    /**
     * Renders the futuristic deep-space terminal frame with subtle holographic grid,
     * cosmic header banner, neon top glow, and chamfered tier-colored corner brackets.
     */
    protected void drawFuturisticPanel(GuiGraphics graphics, int x, int y, int width, int height, int dividerY) {
        int accent = getTier().getAccentColor();
        int accentRgb = accent & 0x00FFFFFF;

        // Soft outer neon drop-shadow / halo
        graphics.fill(x - 3, y - 3, x + width + 3, y + height + 3, 0x33000000);
        graphics.fill(x - 2, y - 2, x + width + 2, y + height + 2, 0x26000000 | accentRgb);
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF030509);

        // Main deep-space obsidian vertical gradient
        graphics.fillGradient(x, y, x + width, y + height, 0xF40B1220, 0xF6060A12);

        // Real deep-space nebula photo subtly blended inside the top header strip
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(0.85f, 0.92f, 1.0f, 0.42f);
        graphics.blit(TEX_SPACE_BG, x + 1, y + 1, width - 2, 20, 0.0f, 0.0f, 256, 128, 256, 128);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        // Subtle holographic micro-grid across the console background
        int gridColor = 0x0D7DD3FC;
        for (int gx = x + 12; gx < x + width; gx += 12) {
            graphics.fill(gx, y + 21, gx + 1, y + height - 1, gridColor);
        }
        for (int gy = y + 26; gy < y + height; gy += 12) {
            graphics.fill(x + 1, gy, x + width - 1, gy + 1, gridColor);
        }

        // Top neon accent bar + soft vertical bloom
        graphics.fill(x + 2, y + 1, x + width - 2, y + 3, accent);
        graphics.fillGradient(x + 2, y + 3, x + width - 2, y + 13, 0x36000000 | accentRgb, 0x00000000 | accentRgb);

        // Header bottom laser hairline
        graphics.fill(x + 6, y + 20, x + width - 6, y + 21, 0x55000000 | accentRgb);
        graphics.fill(x + 6, y + 20, x + 22, y + 21, accent);
        graphics.fill(x + width - 22, y + 20, x + width - 6, y + 21, accent);

        // Subtle laser divider above player inventory
        if (dividerY > 0) {
            graphics.fill(x + 10, dividerY, x + width - 10, dividerY + 1, 0x38000000 | accentRgb);
            graphics.fill(x + width / 2 - 20, dividerY, x + width / 2 + 20, dividerY + 1, 0x88000000 | accentRgb);
        }

        // Crisp thin metallic outer border
        graphics.fill(x, y, x + width, y + 1, 0xFF233046);
        graphics.fill(x, y + height - 1, x + width, y + height, 0xFF151E2E);
        graphics.fill(x, y, x + 1, y + height, 0xFF1E293D);
        graphics.fill(x + width - 1, y, x + width, y + height, 0xFF1A2436);

        // Glowing L-shaped corner brackets on all 4 corners
        drawTechBrackets(graphics, x, y, width, height, 8, accent);

        // Compact Tier micro-badge ("T1".."T5") on left of header
        int bx = x + 6;
        int by = y + 6;
        int bw = 18;
        int bh = 11;
        graphics.fill(bx, by, bx + bw, by + bh, 0xCC060A12);
        drawThinBorder(graphics, bx, by, bw, bh, 0xBB000000 | accentRgb);
        graphics.drawCenteredString(this.font, "T" + getTier().getLevel(), bx + bw / 2, by + 2, accent);

        // Pulsing status telemetry dot on right of header
        float pulse = 0.55f + 0.45f * (float) Math.sin((System.currentTimeMillis() % 2000L) * Math.PI * 2.0 / 2000.0);
        int dotAlpha = Math.round(pulse * 255) << 24;
        int dx = x + width - 12;
        int dy = y + 9;
        graphics.fill(dx - 1, dy - 1, dx + 5, dy + 5, 0x44000000 | accentRgb);
        graphics.fill(dx, dy, dx + 4, dy + 4, dotAlpha | accentRgb);
    }

    /**
     * Draws a dark translucent frosted cyber-glass card with optional tier corner ticks.
     */
    protected void drawGlassCard(GuiGraphics graphics, int x, int y, int width, int height, int borderArgb, boolean brackets) {
        graphics.fillGradient(x, y, x + width, y + height, 0xCC070C16, 0xDD04070E);
        drawThinBorder(graphics, x, y, width, height, borderArgb);
        if (brackets) {
            drawTechBrackets(graphics, x, y, width, height, 4, getTier().getAccentColor());
        }
    }

    protected void drawThinBorder(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y, x + 1, y + height, color);
        graphics.fill(x + width - 1, y, x + width, y + height, color);
    }

    protected void drawTechBrackets(GuiGraphics graphics, int x, int y, int width, int height, int len, int color) {
        // Top-left
        graphics.fill(x, y, x + len, y + 1, color);
        graphics.fill(x, y, x + 1, y + len, color);
        // Top-right
        graphics.fill(x + width - len, y, x + width, y + 1, color);
        graphics.fill(x + width - 1, y, x + width, y + len, color);
        // Bottom-left
        graphics.fill(x, y + height - 1, x + len, y + height, color);
        graphics.fill(x, y + height - len, x + 1, y + height, color);
        // Bottom-right
        graphics.fill(x + width - len, y + height - 1, x + width, y + height, color);
        graphics.fill(x + width - 1, y + height - len, x + width, y + height, color);
    }

    protected void drawHoloSlot(GuiGraphics graphics, int slotX, int slotY, int highlightBorder) {
        int x = slotX - 1;
        int y = slotY - 1;
        graphics.fill(x, y, x + 18, y + 18, 0xCC050911);
        graphics.fill(x, y, x + 18, y + 1, 0xFF020408);
        graphics.fill(x, y, x + 1, y + 18, 0xFF020408);
        graphics.fill(x, y + 17, x + 18, y + 18, highlightBorder);
        graphics.fill(x + 17, y, x + 18, y + 18, highlightBorder);
        // Subtle corner sparkle pixel
        graphics.fill(x + 1, y + 1, x + 2, y + 2, 0x22FFFFFF);
    }

    protected void drawPlayerInventorySlots(GuiGraphics graphics, int startX, int invY, int hotbarY) {
        int edge = 0xFF213047;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawHoloSlot(graphics, startX + col * 18, invY + row * 18, edge);
            }
        }
        int hotbarEdge = 0x55000000 | (getTier().getAccentColor() & 0x00FFFFFF);
        for (int col = 0; col < 9; col++) {
            drawHoloSlot(graphics, startX + col * 18, hotbarY, hotbarEdge);
        }
    }

    /**
     * Draws a futuristic vertical FE energy chamber filled with a REAL orange-gold electric
     * lightning/plasma photo ({@code plasma_energy.png}), clipped bottom-up to the fill ratio.
     */
    protected void drawPlasmaEnergyBar(GuiGraphics graphics, int x, int y, int width, int height, int stored, int capacity) {
        // Outer recessed chamber
        graphics.fill(x - 2, y - 2, x + width + 2, y + height + 2, 0xFF03060B);
        drawThinBorder(graphics, x - 1, y - 1, width + 2, height + 2, 0xFF28374E);
        graphics.fill(x, y, x + width, y + height, 0xFF05080F);

        // Subtle empty-state vertical coil lines
        graphics.fill(x + width / 2, y + 2, x + width / 2 + 1, y + height - 2, 0x18FF8833);

        if (capacity > 0 && stored > 0) {
            float ratio = Math.max(0.0f, Math.min(1.0f, (float) stored / capacity));
            int filledHeight = Math.max(2, Math.round(height * ratio));
            int top = y + height - filledHeight;

            // Clip real electric plasma lightning photo to exact fill height
            graphics.enableScissor(x, top, x + width, y + height);
            RenderSystem.enableBlend();
            float flicker = 0.92f + 0.08f * (float) Math.sin((System.currentTimeMillis() % 900L) * Math.PI * 2.0 / 900.0);
            RenderSystem.setShaderColor(1.0f, flicker, flicker, 1.0f);
            graphics.blit(TEX_PLASMA_ENERGY, x, y, width, height, 0.0f, 0.0f, 64, 256, 64, 256);
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

            // Glass tube specular reflection highlight on left edge
            graphics.fill(x + 1, top, x + 3, y + height, 0x35FFFFFF);
            graphics.disableScissor();

            // Glowing hot plasma meniscus cap at fill surface
            graphics.fill(x, top, x + width, Math.min(top + 1, y + height), 0xFFFFF3B0);
            if (top > y) {
                graphics.fill(x, top - 1, x + width, top, 0x66FF9E00);
            }
        }

        // Precision measurement ticks
        for (int i = 1; i < 8; i++) {
            int tickY = y + (height * i) / 8;
            int tickLen = (i % 2 == 0) ? 5 : 2;
            graphics.fill(x, tickY, x + tickLen, tickY + 1, 0x66000000);
            graphics.fill(x + width - tickLen, tickY, x + width, tickY + 1, 0x66000000);
        }

        // Glowing corner ticks on energy housing
        drawTechBrackets(graphics, x - 1, y - 1, width + 2, height + 2, 3, 0xFFFF9E00);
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
        // Title centered neatly between the left T-badge and right status LED
        int maxTitleWidth = this.imageWidth - 54;
        drawScaledCenteredText(graphics, this.title, this.imageWidth / 2 + 2, 8, maxTitleWidth, COLOR_TEXT_PRIMARY, true);
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, COLOR_TEXT_SECONDARY, false);
    }
}
