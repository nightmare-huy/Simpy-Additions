package com.nightmare.simplyadditions.client.screen;

import com.nightmare.simplyadditions.blockentity.ConduitBlockEntity;
import com.nightmare.simplyadditions.menu.ConduitFilterMenu;
import com.nightmare.simplyadditions.network.ConduitFilterPayload;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Classic Vanilla Minecraft style GUI ({@code #C6C6C6}) for a conduit's 9-slot {@code EXTRACT} filter
 * with native vanilla Blacklist / Whitelist and Clear buttons.
 */
public class ConduitFilterScreen extends BaseMachineScreen<ConduitFilterMenu> {
    private static final int GUI_WIDTH = 212;
    private static final int GUI_HEIGHT = 180;

    private Button modeButton;

    public ConduitFilterScreen(ConduitFilterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, GUI_WIDTH, GUI_HEIGHT);
        this.inventoryLabelX = ConduitFilterMenu.PLAYER_INV_X;
        this.inventoryLabelY = ConduitFilterMenu.PLAYER_INV_Y - 11;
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

    @Override
    protected void init() {
        super.init();
        this.modeButton = addRenderableWidget(Button.builder(
                        getModeLabel(),
                        btn -> PacketDistributor.sendToServer(new ConduitFilterPayload(
                                menu.getBlockPos(), menu.getSide().get3DDataValue(), ConduitFilterPayload.ACTION_TOGGLE_MODE)))
                .bounds(leftPos + 24, topPos + 64, 114, 18)
                .build());

        addRenderableWidget(Button.builder(
                        Component.translatable("gui.simplyadditions.filter.clear"),
                        btn -> PacketDistributor.sendToServer(new ConduitFilterPayload(
                                menu.getBlockPos(), menu.getSide().get3DDataValue(), ConduitFilterPayload.ACTION_CLEAR)))
                .bounds(leftPos + 142, topPos + 64, 46, 18)
                .build());
    }

    private Component getModeLabel() {
        return menu.isWhitelist()
                ? Component.translatable("gui.simplyadditions.filter.whitelist")
                : Component.translatable("gui.simplyadditions.filter.blacklist");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.modeButton != null) {
            this.modeButton.setMessage(getModeLabel());
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawVanillaPanel(graphics, leftPos, topPos, imageWidth, imageHeight);

        drawVanillaInset(graphics, leftPos + 18, topPos + 26, 176, 60);

        for (int col = 0; col < ConduitBlockEntity.FILTER_SLOTS; col++) {
            drawVanillaSlot(graphics,
                    leftPos + ConduitFilterMenu.FILTER_X + col * 18,
                    topPos + ConduitFilterMenu.FILTER_Y);
        }

        drawPlayerInventorySlots(graphics,
                leftPos + ConduitFilterMenu.PLAYER_INV_X,
                topPos + ConduitFilterMenu.PLAYER_INV_Y,
                topPos + ConduitFilterMenu.HOTBAR_Y);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component dirName = Component.translatable("gui.simplyadditions.dir." + menu.getSide().getName());
        Component subtitle = Component.translatable("gui.simplyadditions.filter.subtitle", dirName);
        drawScaledCenteredText(graphics, subtitle, imageWidth / 2, 30, 168, COLOR_TEXT_SECONDARY, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
