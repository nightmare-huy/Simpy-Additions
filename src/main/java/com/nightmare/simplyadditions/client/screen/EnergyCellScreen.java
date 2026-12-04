package com.nightmare.simplyadditions.client.screen;

import com.nightmare.simplyadditions.menu.EnergyCellMenu;
import com.nightmare.simplyadditions.network.CycleCellSidePayload;
import com.nightmare.simplyadditions.util.EnergyFormat;
import com.nightmare.simplyadditions.util.MachineTier;
import com.nightmare.simplyadditions.util.SideIoMode;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Classic Vanilla Minecraft style GUI ({@code #C6C6C6}) for Energy Storage Cells (10M / 100M / 2G FE),
 * featuring an interactive 6-side cube net configurator ({@code Input} [Blue], {@code Output} [Orange], {@code Disabled} [Gray]).
 */
public class EnergyCellScreen extends BaseMachineScreen<EnergyCellMenu> {
    private static final int GUI_WIDTH = 212;
    private static final int GUI_HEIGHT = 200;
    private static final int ENERGY_X = 12;
    private static final int ENERGY_Y = 27;
    private static final int ENERGY_W = 20;
    private static final int ENERGY_H = 74;

    private static final int BTN_SIZE = 18;
    private static final int CUBE_ORIGIN_X = 136;
    private static final int CUBE_ORIGIN_Y = 39;

    private record SideButton(Direction dir, String labelKey, int relX, int relY) {
    }

    private final List<SideButton> sideButtons = new ArrayList<>(6);

    public EnergyCellScreen(EnergyCellMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
        this.inventoryLabelX = EnergyCellMenu.PLAYER_INV_X;
        this.inventoryLabelY = EnergyCellMenu.PLAYER_INV_Y - 11;
    }

    @Override
    protected MachineTier getTier() {
        return menu.getTier().toDisplayTier();
    }

    @Override
    protected String getBadgeText() {
        return "T" + menu.getTier().getLevel();
    }

    @Override
    protected int getBadgeColor() {
        return menu.getTier().getBadgeColor();
    }

    private List<SideButton> computeSideButtons() {
        sideButtons.clear();
        Direction front = menu.getFacing();
        if (front.getAxis().isVertical()) {
            front = Direction.NORTH;
        }
        Direction back = front.getOpposite();
        Direction left = front.getClockWise();
        Direction right = front.getCounterClockWise();

        int step = BTN_SIZE + 2;
        sideButtons.add(new SideButton(Direction.UP, "gui.simplyadditions.side.up", CUBE_ORIGIN_X + step, CUBE_ORIGIN_Y));
        sideButtons.add(new SideButton(left, "gui.simplyadditions.side.left", CUBE_ORIGIN_X, CUBE_ORIGIN_Y + step));
        sideButtons.add(new SideButton(front, "gui.simplyadditions.side.front", CUBE_ORIGIN_X + step, CUBE_ORIGIN_Y + step));
        sideButtons.add(new SideButton(right, "gui.simplyadditions.side.right", CUBE_ORIGIN_X + step * 2, CUBE_ORIGIN_Y + step));
        sideButtons.add(new SideButton(Direction.DOWN, "gui.simplyadditions.side.down", CUBE_ORIGIN_X + step, CUBE_ORIGIN_Y + step * 2));
        sideButtons.add(new SideButton(back, "gui.simplyadditions.side.back", CUBE_ORIGIN_X + step * 2, CUBE_ORIGIN_Y + step * 2));
        return sideButtons;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawVanillaPanel(graphics, leftPos, topPos, imageWidth, imageHeight);

        long stored = menu.getEnergyStored();
        long cap = menu.getEnergyCapacity();
        double ratio = cap > 0L ? Math.max(0.0, Math.min(1.0, (double) stored / cap)) : 0.0;
        drawPlasmaEnergyBarRatio(graphics, leftPos + ENERGY_X, topPos + ENERGY_Y, ENERGY_W, ENERGY_H, ratio);

        // Left telemetry inset
        drawVanillaInset(graphics, leftPos + 38, topPos + 27, 88, 74);
        drawVanillaHorizontalBar(graphics, leftPos + 44, topPos + 84, 76, 8, (float) ratio, 0xFFEA580C, 0xFFF59E0B);

        // Right 6-side configurator inset
        drawVanillaInset(graphics, leftPos + 130, topPos + 27, 70, 74);

        for (SideButton sb : computeSideButtons()) {
            SideIoMode mode = menu.getSideMode(sb.dir());
            int bx = leftPos + sb.relX();
            int by = topPos + sb.relY();
            boolean hover = isMouseOverArea(mouseX, mouseY, bx, by, BTN_SIZE, BTN_SIZE);

            // Classic raised vanilla bevel filled with Input(Blue)/Output(Orange)/Disabled(Gray)
            graphics.fill(bx, by, bx + BTN_SIZE, by + BTN_SIZE, hover ? mode.getHighlightColor() : mode.getFillColor());
            graphics.fill(bx, by, bx + BTN_SIZE - 1, by + 1, 0xCCFFFFFF);
            graphics.fill(bx, by, bx + 1, by + BTN_SIZE - 1, 0xCCFFFFFF);
            graphics.fill(bx + 1, by + BTN_SIZE - 1, bx + BTN_SIZE, by + BTN_SIZE, 0xAA000000);
            graphics.fill(bx + BTN_SIZE - 1, by + 1, bx + BTN_SIZE, by + BTN_SIZE, 0xAA000000);

            String dirLetter = sb.dir().getName().substring(0, 1).toUpperCase();
            graphics.drawCenteredString(this.font, dirLetter, bx + BTN_SIZE / 2, by + 5, 0xFFFFFFFF);
        }

        drawPlayerInventorySlots(graphics,
                leftPos + EnergyCellMenu.PLAYER_INV_X,
                topPos + EnergyCellMenu.PLAYER_INV_Y,
                topPos + EnergyCellMenu.HOTBAR_Y);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);

        long stored = menu.getEnergyStored();
        long cap = menu.getEnergyCapacity();
        int pct = cap > 0L ? (int) Math.round((stored * 100.0) / cap) : 0;

        drawScaledLeftText(graphics, Component.translatable("gui.simplyadditions.cell.stored_label"),
                44, 32, 76, COLOR_TEXT_SECONDARY, false);
        drawScaledLeftText(graphics, Component.literal(EnergyFormat.compact(stored) + " / " + EnergyFormat.compact(cap) + " FE"),
                44, 43, 76, COLOR_TEXT_PRIMARY, false);

        drawScaledLeftText(graphics, Component.translatable("gui.simplyadditions.cell.io_rate_label"),
                44, 57, 76, COLOR_TEXT_SECONDARY, false);
        drawScaledLeftText(graphics, Component.literal(EnergyFormat.compact(menu.getTier().getCellTransferRate()) + " FE/t"),
                44, 68, 76, COLOR_TEXT_AMBER, false);

        drawScaledCenteredText(graphics, Component.literal(pct + "%"), 82, 93, 76, COLOR_TEXT_PRIMARY, false);

        // Sides header
        drawScaledCenteredText(graphics, Component.translatable("gui.simplyadditions.cell.sides_header"),
                165, 30, 64, COLOR_TEXT_PRIMARY, false);

        // Compact color legend dots under bottom-left corner of cube net
        graphics.fill(136, 80, 141, 85, SideIoMode.INPUT.getFillColor());
        graphics.fill(136, 87, 141, 92, SideIoMode.OUTPUT.getFillColor());
        graphics.fill(136, 94, 141, 99, SideIoMode.DISABLED.getFillColor());
        drawScaledLeftText(graphics, Component.literal("I"), 143, 79, 10, COLOR_TEXT_SECONDARY, false);
        drawScaledLeftText(graphics, Component.literal("O"), 143, 86, 10, COLOR_TEXT_SECONDARY, false);
        drawScaledLeftText(graphics, Component.literal("X"), 143, 93, 10, COLOR_TEXT_SECONDARY, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 || button == 1) {
            for (SideButton sb : computeSideButtons()) {
                int bx = leftPos + sb.relX();
                int by = topPos + sb.relY();
                if (isMouseOverArea((int) mouseX, (int) mouseY, bx, by, BTN_SIZE, BTN_SIZE)) {
                    PacketDistributor.sendToServer(new CycleCellSidePayload(menu.getBlockPos(), sb.dir().get3DDataValue()));
                    if (this.minecraft != null) {
                        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        if (isMouseOverArea(mouseX, mouseY, leftPos + ENERGY_X, topPos + ENERGY_Y, ENERGY_W, ENERGY_H)) {
            long stored = menu.getEnergyStored();
            long cap = menu.getEnergyCapacity();
            int pct = cap > 0L ? (int) Math.round((stored * 100.0) / cap) : 0;
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("gui.simplyadditions.energy_tooltip",
                            EnergyFormat.exact(stored), EnergyFormat.exact(cap)).withStyle(ChatFormatting.AQUA),
                    Component.literal(pct + "%").withStyle(ChatFormatting.GRAY)
            ), mouseX, mouseY);
            return;
        }

        for (SideButton sb : computeSideButtons()) {
            if (isMouseOverArea(mouseX, mouseY, leftPos + sb.relX(), topPos + sb.relY(), BTN_SIZE, BTN_SIZE)) {
                SideIoMode mode = menu.getSideMode(sb.dir());
                graphics.renderComponentTooltip(this.font, List.of(
                        Component.translatable(sb.labelKey())
                                .append(Component.literal(" ("))
                                .append(Component.translatable("gui.simplyadditions.dir." + sb.dir().getName()))
                                .append(Component.literal(")"))
                                .withStyle(ChatFormatting.WHITE),
                        mode.getDisplayName(),
                        Component.translatable("gui.simplyadditions.cell.click_cycle").withStyle(ChatFormatting.GRAY)
                ), mouseX, mouseY);
                return;
            }
        }
    }
}
