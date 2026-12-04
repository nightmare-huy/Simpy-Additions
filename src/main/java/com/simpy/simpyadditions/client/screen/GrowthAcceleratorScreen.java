package com.simpy.simpyadditions.client.screen;

import com.simpy.simpyadditions.menu.GrowthAcceleratorMenu;
import com.simpy.simpyadditions.network.CycleRedstoneModePayload;
import com.simpy.simpyadditions.network.SetRadiusPayload;
import com.simpy.simpyadditions.network.ToggleAreaRenderPayload;
import com.simpy.simpyadditions.util.EnergyFormat;
import com.simpy.simpyadditions.util.MachineTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * GUI Screen for all 5 tiers of Mechanical Growth Accelerators.
 * Features:
 * <ul>
 *   <li>Energy Bar with tooltip showing {@code Current / Max FE} and live {@code X FE/t} usage</li>
 *   <li>Radius selector buttons {@code [-]} and {@code [+]} with live zone readout</li>
 *   <li>{@code Show Working Area} toggle button for 3D bounding-box rendering</li>
 *   <li>{@code Redstone Mode} cycle button (Always Active / High Signal / Low Signal)</li>
 * </ul>
 */
public class GrowthAcceleratorScreen extends BaseMachineScreen<GrowthAcceleratorMenu> {
    private static final int ENERGY_X = 12;
    private static final int ENERGY_Y = 23;
    private static final int ENERGY_W = 16;
    private static final int ENERGY_H = 72;

    private Button minusButton;
    private Button plusButton;
    private Button areaButton;
    private Button redstoneButton;

    public GrowthAcceleratorScreen(GrowthAcceleratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 192);
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 99;
    }

    @Override
    protected MachineTier getTier() {
        return this.menu.getTier();
    }

    @Override
    protected void init() {
        super.init();

        int controlsX = this.leftPos + 36;
        int controlsW = 132;

        // Radius [-] and [+] buttons
        this.minusButton = this.addRenderableWidget(
                Button.builder(Component.literal("-"), btn ->
                                PacketDistributor.sendToServer(new SetRadiusPayload(this.menu.getBlockPos(), -1)))
                        .bounds(controlsX, this.topPos + 24, 20, 18)
                        .build()
        );

        this.plusButton = this.addRenderableWidget(
                Button.builder(Component.literal("+"), btn ->
                                PacketDistributor.sendToServer(new SetRadiusPayload(this.menu.getBlockPos(), 1)))
                        .bounds(controlsX + controlsW - 20, this.topPos + 24, 20, 18)
                        .build()
        );

        // Show Working Area toggle
        this.areaButton = this.addRenderableWidget(
                Button.builder(Component.empty(), btn ->
                                PacketDistributor.sendToServer(new ToggleAreaRenderPayload(this.menu.getBlockPos())))
                        .bounds(controlsX, this.topPos + 54, controlsW, 18)
                        .build()
        );

        // Redstone Mode toggle
        this.redstoneButton = this.addRenderableWidget(
                Button.builder(Component.empty(), btn ->
                                PacketDistributor.sendToServer(new CycleRedstoneModePayload(this.menu.getBlockPos())))
                        .bounds(controlsX, this.topPos + 76, controlsW, 18)
                        .build()
        );

        updateButtonStates();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtonStates();
    }

    private void updateButtonStates() {
        int radius = this.menu.getRadius();
        int maxRadius = this.menu.getMaxRadius();
        if (this.minusButton != null) {
            this.minusButton.active = radius > 1;
        }
        if (this.plusButton != null) {
            this.plusButton.active = radius < maxRadius;
        }
        if (this.areaButton != null) {
            boolean showing = this.menu.isShowArea();
            Component stateText = Component.translatable(
                    showing ? "gui.simpyadditions.state.on" : "gui.simpyadditions.state.off"
            ).withStyle(showing ? ChatFormatting.GREEN : ChatFormatting.RED);
            this.areaButton.setMessage(Component.translatable("gui.simpyadditions.show_area", stateText));
        }
        if (this.redstoneButton != null) {
            this.redstoneButton.setMessage(Component.translatable(
                    "gui.simpyadditions.redstone_mode",
                    this.menu.getRedstoneMode().getDisplayName()
            ));
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        drawMachinePanel(graphics, x, y, this.imageWidth, this.imageHeight);
        drawPlayerInventorySlots(graphics, x + 8, y + 110, y + 168);

        // Energy bar
        drawEnergyBar(graphics, x + ENERGY_X, y + ENERGY_Y, ENERGY_W, ENERGY_H,
                this.menu.getEnergyStored(), this.menu.getMaxEnergyStored());

        // Radius readout card between [-] and [+]
        int cardX = x + 58;
        int cardY = y + 24;
        int cardW = 88;
        int cardH = 18;
        drawInsetCard(graphics, cardX, cardY, cardW, cardH);

        int r = this.menu.getRadius();
        int dim = r * 2 + 1;
        Component radiusLabel = Component.translatable("gui.simpyadditions.radius_value", r, dim, dim);
        graphics.drawCenteredString(this.font, radiusLabel, cardX + cardW / 2, cardY + 5, COLOR_TEXT_PRIMARY);

        // Thin growth cycle progress bar below radius row
        int progX = x + 36;
        int progY = y + 45;
        int progW = 132;
        int progH = 5;
        drawInsetCard(graphics, progX, progY, progW, progH);
        int interval = Math.max(1, this.menu.getInterval());
        float progress = Math.max(0.0f, Math.min(1.0f, (float) this.menu.getTickCounter() / interval));
        int fillW = Math.round((progW - 2) * progress);
        if (fillW > 0) {
            graphics.fill(progX + 1, progY + 1, progX + 1 + fillW, progY + progH - 1, getTier().getAccentColor());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        int barX = this.leftPos + ENERGY_X;
        int barY = this.topPos + ENERGY_Y;
        if (isMouseOverArea(mouseX, mouseY, barX - 1, barY - 1, ENERGY_W + 2, ENERGY_H + 2)) {
            int stored = this.menu.getEnergyStored();
            int max = this.menu.getMaxEnergyStored();
            int usage = this.menu.getCurrentEnergyCost();
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("tooltip.simpyadditions.energy_stored",
                                    EnergyFormat.exact(stored), EnergyFormat.exact(max))
                            .withStyle(ChatFormatting.WHITE),
                    Component.translatable("tooltip.simpyadditions.energy_consumption",
                                    EnergyFormat.exact(usage))
                            .withStyle(ChatFormatting.YELLOW)
            ), mouseX, mouseY);
        }
    }
}
