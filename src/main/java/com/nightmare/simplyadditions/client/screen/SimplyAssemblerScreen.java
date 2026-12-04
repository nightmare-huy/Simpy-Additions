package com.nightmare.simplyadditions.client.screen;

import com.nightmare.simplyadditions.blockentity.SimplyAssemblerBlockEntity;
import com.nightmare.simplyadditions.menu.SimplyAssemblerMenu;
import com.nightmare.simplyadditions.util.AssemblerTier;
import com.nightmare.simplyadditions.util.EnergyFormat;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

/**
 * Classic Vanilla Minecraft style GUI ({@code #C6C6C6}) for the 3-tier Simply Assembler.
 * Displays the 3x3 crafting grid, progress arrow, output slot, real-photo FE bar,
 * current assembler tier &amp; speed multiplier, and tier/energy warnings.
 */
public class SimplyAssemblerScreen extends BaseMachineScreen<SimplyAssemblerMenu> {
    public static final int GUI_WIDTH = 214;
    public static final int GUI_HEIGHT = 196;

    public static final int ENERGY_X = 12;
    public static final int ENERGY_Y = 29;
    public static final int ENERGY_W = 18;
    public static final int ENERGY_H = 68;

    public static final int PROGRESS_X = 109;
    public static final int PROGRESS_Y = 59;
    public static final int PROGRESS_W = 44;
    public static final int PROGRESS_H = 11;

    public SimplyAssemblerScreen(SimplyAssemblerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
        this.inventoryLabelX = SimplyAssemblerMenu.PLAYER_INV_X;
        this.inventoryLabelY = SimplyAssemblerMenu.PLAYER_INV_Y - 11;
    }

    @Override
    protected MachineTier getTier() {
        return switch (menu.getAssemblerTier()) {
            case BASIC -> MachineTier.BASIC;
            case ADVANCED -> MachineTier.ADVANCED;
            case ULTIMATE -> MachineTier.ELITE;
        };
    }

    @Override
    protected String getBadgeText() {
        return menu.getAssemblerTier().getBadgeText();
    }

    @Override
    protected int getBadgeColor() {
        return menu.getAssemblerTier().getAccentColor();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawVanillaPanel(graphics, leftPos, topPos, imageWidth, imageHeight);

        // Vertical real-photo plasma/lightning FE bar
        drawPlasmaEnergyBar(graphics, leftPos + ENERGY_X, topPos + ENERGY_Y, ENERGY_W, ENERGY_H,
                menu.getEnergyStored(), menu.getEnergyCapacity());

        // Recessed assembly chamber panel
        drawVanillaInset(graphics, leftPos + 38, topPos + 27, 164, 72);

        // 3x3 input grid slots
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                drawVanillaSlot(graphics,
                        leftPos + SimplyAssemblerMenu.INPUT_GRID_X + col * 18,
                        topPos + SimplyAssemblerMenu.INPUT_GRID_Y + row * 18);
            }
        }

        // Large classic vanilla-beveled output frame
        int ox = leftPos + SimplyAssemblerMenu.OUTPUT_SLOT_X;
        int oy = topPos + SimplyAssemblerMenu.OUTPUT_SLOT_Y;
        graphics.fill(ox - 4, oy - 4, ox + 20, oy + 20, VANILLA_DARK_SHADOW);
        graphics.fill(ox - 3, oy - 3, ox + 20, oy + 20, VANILLA_HIGHLIGHT);
        graphics.fill(ox - 3, oy - 3, ox + 19, oy + 19, 0xFFA2A2A2);
        drawVanillaSlot(graphics, ox, oy);

        // Horizontal progress bar between 3x3 grid and output slot
        float ratio = menu.getStatus() == SimplyAssemblerBlockEntity.STATUS_WORKING
                || menu.getStatus() == SimplyAssemblerBlockEntity.STATUS_NO_POWER
                ? (float) menu.getProgress() / menu.getMaxProgress()
                : 0.0f;
        int barColStart = menu.getStatus() == SimplyAssemblerBlockEntity.STATUS_NO_POWER ? 0xFFB91C1C : 0xFF2563EB;
        int barColEnd = menu.getStatus() == SimplyAssemblerBlockEntity.STATUS_NO_POWER ? 0xFFEF4444 : 0xFF38BDF8;
        drawVanillaHorizontalBar(graphics, leftPos + PROGRESS_X, topPos + PROGRESS_Y, PROGRESS_W, PROGRESS_H,
                ratio, barColStart, barColEnd);

        // Small directional arrow tip on right of progress bar
        int ax = leftPos + PROGRESS_X + PROGRESS_W + 1;
        int ay = topPos + PROGRESS_Y + PROGRESS_H / 2;
        int tipCol = ratio > 0.95f ? barColEnd : 0xFF555555;
        graphics.fill(ax, ay - 3, ax + 1, ay + 4, tipCol);
        graphics.fill(ax + 1, ay - 2, ax + 2, ay + 3, tipCol);
        graphics.fill(ax + 2, ay - 1, ax + 3, ay + 2, tipCol);
        graphics.fill(ax + 3, ay, ax + 4, ay + 1, tipCol);

        // Player inventory slots
        drawPlayerInventorySlots(graphics,
                leftPos + SimplyAssemblerMenu.PLAYER_INV_X,
                topPos + SimplyAssemblerMenu.PLAYER_INV_Y,
                topPos + SimplyAssemblerMenu.HOTBAR_Y);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);

        AssemblerTier tier = menu.getAssemblerTier();

        // Top row inside recessed panel: 3x3 label on left, current assembler tier + speed on right
        graphics.drawString(this.font, Component.translatable("gui.simplyadditions.assembler.grid"),
                46, 30, COLOR_TEXT_SECONDARY, false);
        Component tierBadge = Component.translatable("gui.simplyadditions.assembler.tier_info",
                tier.getLevel(), tier.getFormattedSpeed());
        drawScaledCenteredText(graphics, tierBadge, 152, 30, 92, COLOR_TEXT_PRIMARY, false);

        int centerX = PROGRESS_X + PROGRESS_W / 2;
        int status = menu.getStatus();

        // Progress percentage above progress bar
        int pct = (status == SimplyAssemblerBlockEntity.STATUS_WORKING
                || status == SimplyAssemblerBlockEntity.STATUS_NO_POWER)
                ? Math.round(((float) menu.getProgress() / menu.getMaxProgress()) * 100.0f)
                : 0;
        drawScaledCenteredText(graphics, Component.literal(pct + "%"), centerX, 49, 44,
                status == SimplyAssemblerBlockEntity.STATUS_WORKING ? COLOR_TEXT_AMBER : COLOR_TEXT_SECONDARY, false);

        // Cost per tick beneath progress bar
        if (menu.getCostPerTick() > 0 && status != SimplyAssemblerBlockEntity.STATUS_TIER_TOO_LOW) {
            Component costText = Component.literal("-" + EnergyFormat.compact(menu.getCostPerTick()) + " FE/t");
            drawScaledCenteredText(graphics, costText, centerX, 74, 54,
                    status == SimplyAssemblerBlockEntity.STATUS_WORKING ? COLOR_TEXT_AMBER : 0xFFA12020, false);
        }

        // Live status message (bottom of right side)
        Component statusComp;
        int statusColor;
        switch (status) {
            case SimplyAssemblerBlockEntity.STATUS_WORKING -> {
                statusComp = Component.translatable("gui.simplyadditions.assembler.working");
                statusColor = COLOR_TEXT_GREEN;
            }
            case SimplyAssemblerBlockEntity.STATUS_NO_POWER -> {
                statusComp = Component.translatable("gui.simplyadditions.assembler.no_power");
                statusColor = 0xFFB91C1C;
            }
            case SimplyAssemblerBlockEntity.STATUS_TIER_TOO_LOW -> {
                statusComp = Component.translatable("gui.simplyadditions.assembler.tier_required",
                        menu.getRequiredTier());
                statusColor = 0xFFB91C1C;
            }
            case SimplyAssemblerBlockEntity.STATUS_OUTPUT_FULL -> {
                statusComp = Component.translatable("gui.simplyadditions.assembler.output_full");
                statusColor = COLOR_TEXT_AMBER;
            }
            default -> {
                statusComp = Component.translatable("gui.simplyadditions.assembler.idle");
                statusColor = COLOR_TEXT_SECONDARY;
            }
        }
        drawScaledCenteredText(graphics, statusComp, 150, 86, 94, statusColor, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        // Energy bar tooltip
        if (isMouseOverArea(mouseX, mouseY, leftPos + ENERGY_X, topPos + ENERGY_Y, ENERGY_W, ENERGY_H)) {
            int stored = menu.getEnergyStored();
            int cap = menu.getEnergyCapacity();
            int pct = cap > 0 ? Math.round((stored * 100.0f) / cap) : 0;
            AssemblerTier t = menu.getAssemblerTier();
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("gui.simplyadditions.energy_tooltip",
                            EnergyFormat.exact(stored), EnergyFormat.exact(cap)).withStyle(ChatFormatting.AQUA),
                    Component.translatable("tooltip.simplyadditions.assembler.max_power",
                            EnergyFormat.exact(t.getMaxConsumption())).withStyle(ChatFormatting.YELLOW),
                    Component.literal(pct + "%").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
        }

        // Progress bar tooltip
        if (isMouseOverArea(mouseX, mouseY, leftPos + PROGRESS_X, topPos + PROGRESS_Y, PROGRESS_W + 4, PROGRESS_H)) {
            List<Component> lines = new ArrayList<>();
            if (menu.getStatus() == SimplyAssemblerBlockEntity.STATUS_TIER_TOO_LOW) {
                lines.add(Component.translatable("gui.simplyadditions.assembler.tier_required",
                        menu.getRequiredTier()).withStyle(ChatFormatting.RED));
                lines.add(Component.translatable("gui.simplyadditions.jei.energy_cost",
                        EnergyFormat.exact(menu.getTotalRecipeEnergy())).withStyle(ChatFormatting.AQUA));
            } else if (menu.getTotalRecipeEnergy() > 0) {
                int secTenths = Math.round((menu.getMaxProgress() / 20.0f) * 10.0f);
                lines.add(Component.translatable("gui.simplyadditions.jei.energy_cost",
                        EnergyFormat.exact(menu.getTotalRecipeEnergy())).withStyle(ChatFormatting.AQUA));
                lines.add(Component.literal(menu.getProgress() + " / " + menu.getMaxProgress()
                        + " ticks (" + (secTenths / 10.0f) + "s)").withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.translatable("gui.simplyadditions.assembler.jei_hint")
                        .withStyle(ChatFormatting.GRAY));
            }
            graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
        }
    }
}
