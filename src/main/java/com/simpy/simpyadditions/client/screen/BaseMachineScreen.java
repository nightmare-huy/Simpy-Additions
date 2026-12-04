package com.simpy.simpyadditions.client.screen;

import com.simpy.simpyadditions.util.MachineTier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Base dark-industrial tech GUI screen providing consistent beveled frames, slot recesses,
 * tier accent bars, and glowing FE energy gauges without relying on fragile UV sprite sheets.
 */
public abstract class BaseMachineScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected static final int COLOR_BG_OUTER = 0xFF0E1117;
    protected static final int COLOR_BG_MAIN = 0xFF1C212B;
    protected static final int COLOR_BG_CARD = 0xFF151922;
    protected static final int COLOR_BORDER_LIGHT = 0xFF394254;
    protected static final int COLOR_BORDER_DARK = 0xFF0B0E14;
    protected static final int COLOR_SLOT_BG = 0xFF11151D;
    protected static final int COLOR_SLOT_SHADOW = 0xFF090C11;
    protected static final int COLOR_SLOT_HIGHLIGHT = 0xFF343C4D;
    protected static final int COLOR_TEXT_PRIMARY = 0xFFE6EDF3;
    protected static final int COLOR_TEXT_SECONDARY = 0xFF9AA5B8;

    protected BaseMachineScreen(T menu, Inventory playerInventory, Component title, int width, int height) {
        super(menu, playerInventory, title);
        this.imageWidth = width;
        this.imageHeight = height;
    }

    protected abstract MachineTier getTier();

    protected void drawMachinePanel(GuiGraphics graphics, int x, int y, int width, int height) {
        // Outer dark border
        graphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, COLOR_BG_OUTER);
        // Main metallic panel
        graphics.fill(x, y, x + width, y + height, COLOR_BG_MAIN);
        // Top & left subtle bevel highlight
        graphics.fill(x, y, x + width, y + 1, COLOR_BORDER_LIGHT);
        graphics.fill(x, y, x + 1, y + height, COLOR_BORDER_LIGHT);
        // Bottom & right bevel shadow
        graphics.fill(x, y + height - 1, x + width, y + height, COLOR_BORDER_DARK);
        graphics.fill(x + width - 1, y, x + width, y + height, COLOR_BORDER_DARK);
        // Tier color accent strip at very top
        graphics.fill(x + 2, y + 2, x + width - 2, y + 4, getTier().getAccentColor());
    }

    protected void drawInsetCard(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, COLOR_BG_CARD);
        graphics.fill(x, y, x + width, y + 1, COLOR_SLOT_SHADOW);
        graphics.fill(x, y, x + 1, y + height, COLOR_SLOT_SHADOW);
        graphics.fill(x, y + height - 1, x + width, y + height, COLOR_SLOT_HIGHLIGHT);
        graphics.fill(x + width - 1, y, x + width, y + height, COLOR_SLOT_HIGHLIGHT);
    }

    protected void drawSlotFrame(GuiGraphics graphics, int slotX, int slotY) {
        int x = slotX - 1;
        int y = slotY - 1;
        graphics.fill(x, y, x + 18, y + 18, COLOR_SLOT_BG);
        graphics.fill(x, y, x + 18, y + 1, COLOR_SLOT_SHADOW);
        graphics.fill(x, y, x + 1, y + 18, COLOR_SLOT_SHADOW);
        graphics.fill(x, y + 17, x + 18, y + 18, COLOR_SLOT_HIGHLIGHT);
        graphics.fill(x + 17, y, x + 18, y + 18, COLOR_SLOT_HIGHLIGHT);
    }

    protected void drawPlayerInventorySlots(GuiGraphics graphics, int startX, int invY, int hotbarY) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotFrame(graphics, startX + col * 18, invY + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawSlotFrame(graphics, startX + col * 18, hotbarY);
        }
    }

    /**
     * Draws a vertical glowing FE energy bar with subtle measurement tick marks.
     */
    protected void drawEnergyBar(GuiGraphics graphics, int x, int y, int width, int height, int stored, int capacity) {
        drawInsetCard(graphics, x - 1, y - 1, width + 2, height + 2);
        graphics.fill(x, y, x + width, y + height, 0xFF0A0D12);

        if (capacity > 0 && stored > 0) {
            float ratio = Math.max(0.0f, Math.min(1.0f, (float) stored / capacity));
            int filledHeight = Math.max(1, Math.round(height * ratio));
            int top = y + height - filledHeight;

            // Bright red-orange / crimson gradient typical of FE gauges
            graphics.fillGradient(x, top, x + width, y + height, 0xFFFF6B35, 0xFFB91C1C);
            // Glossy inner highlight stripe
            graphics.fill(x + 2, top, x + 4, y + height, 0x44FFFFFF);
            // Crisp bright meniscus cap
            graphics.fill(x, top, x + width, Math.min(top + 1, y + height), 0xFFFFD166);
        }

        // Subtle horizontal quartile ticks
        for (int i = 1; i < 4; i++) {
            int tickY = y + (height * i) / 4;
            graphics.fill(x, tickY, x + 4, tickY + 1, 0x55000000);
            graphics.fill(x + width - 4, tickY, x + width, tickY + 1, 0x55000000);
        }
    }

    protected boolean isMouseOverArea(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Title centered in header, scaling down smoothly if localized name exceeds header width
        int maxTitleWidth = this.imageWidth - 12;
        int rawWidth = this.font.width(this.title);
        if (rawWidth > maxTitleWidth && rawWidth > 0) {
            float scale = (float) maxTitleWidth / rawWidth;
            graphics.pose().pushPose();
            graphics.pose().translate(this.imageWidth / 2.0f, 8.0f + (this.font.lineHeight * (1.0f - scale)) / 2.0f, 0.0f);
            graphics.pose().scale(scale, scale, 1.0f);
            graphics.drawString(this.font, this.title, -rawWidth / 2, 0, COLOR_TEXT_PRIMARY, false);
            graphics.pose().popPose();
        } else {
            int titleX = (this.imageWidth - rawWidth) / 2;
            graphics.drawString(this.font, this.title, titleX, 8, COLOR_TEXT_PRIMARY, false);
        }
        graphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, COLOR_TEXT_SECONDARY, false);
    }
}
