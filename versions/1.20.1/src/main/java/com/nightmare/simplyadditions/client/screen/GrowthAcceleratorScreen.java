package com.nightmare.simplyadditions.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.menu.GrowthAcceleratorMenu;
import com.nightmare.simplyadditions.network.CycleRedstoneModePayload;
import com.nightmare.simplyadditions.network.SetRadiusPayload;
import com.nightmare.simplyadditions.network.ToggleAreaRenderPayload;
import com.nightmare.simplyadditions.util.EnergyFormat;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import com.nightmare.simplyadditions.network.ModNetworking;

import java.util.List;

/**
 * Vanilla-styled GUI Screen for all 5 tiers of Mechanical Growth Accelerators,
 * featuring real-photo sunlit green sprout & plasma-lightning FE bar inside classic MC frames.
 */
public class GrowthAcceleratorScreen extends BaseMachineScreen<GrowthAcceleratorMenu> {
    private static final ResourceLocation TEX_SPROUT_BIO = SimplyAdditions.id("textures/gui/sprout_bio.png");

    private static final int ENERGY_X = 12;
    private static final int ENERGY_Y = 28;
    private static final int ENERGY_W = 18;
    private static final int ENERGY_H = 77;

    private Button minusButton;
    private Button plusButton;
    private Button areaButton;
    private Button redstoneButton;

    public GrowthAcceleratorScreen(GrowthAcceleratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 212, 204);
        this.inventoryLabelX = GrowthAcceleratorMenu.PLAYER_INV_X;
        this.inventoryLabelY = 111;
    }

    @Override
    protected MachineTier getTier() {
        return this.menu.getTier();
    }

    @Override
    protected void init() {
        super.init();

        int ctrlX = this.leftPos + 92;
        int ctrlW = 108;

        this.minusButton = this.addRenderableWidget(
                Button.builder(Component.literal("-"),
                                btn -> ModNetworking.sendToServer(new SetRadiusPayload(this.menu.getBlockPos(), -1)))
                        .bounds(ctrlX, this.topPos + 28, 20, 20)
                        .build()
        );

        this.plusButton = this.addRenderableWidget(
                Button.builder(Component.literal("+"),
                                btn -> ModNetworking.sendToServer(new SetRadiusPayload(this.menu.getBlockPos(), 1)))
                        .bounds(ctrlX + ctrlW - 20, this.topPos + 28, 20, 20)
                        .build()
        );

        this.areaButton = this.addRenderableWidget(
                Button.builder(Component.empty(),
                                btn -> ModNetworking.sendToServer(new ToggleAreaRenderPayload(this.menu.getBlockPos())))
                        .bounds(ctrlX, this.topPos + 56, ctrlW, 20)
                        .build()
        );

        this.redstoneButton = this.addRenderableWidget(
                Button.builder(Component.empty(),
                                btn -> ModNetworking.sendToServer(new CycleRedstoneModePayload(this.menu.getBlockPos())))
                        .bounds(ctrlX, this.topPos + 84, ctrlW, 20)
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
                    showing ? "gui.simplyadditions.state.on" : "gui.simplyadditions.state.off"
            ).withStyle(showing ? ChatFormatting.GREEN : ChatFormatting.RED);
            this.areaButton.setMessage(Component.translatable("gui.simplyadditions.show_area", stateText));
        }
        if (this.redstoneButton != null) {
            this.redstoneButton.setMessage(Component.translatable(
                    "gui.simplyadditions.redstone_mode",
                    this.menu.getRedstoneMode().getDisplayName()
            ));
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;

        drawVanillaPanel(graphics, x, y, this.imageWidth, this.imageHeight);
        drawPlayerInventorySlots(graphics,
                x + GrowthAcceleratorMenu.PLAYER_INV_X,
                y + GrowthAcceleratorMenu.PLAYER_INV_Y,
                y + GrowthAcceleratorMenu.HOTBAR_Y);

        // Left vanilla-beveled real-photo plasma-lightning FE bar
        drawPlasmaEnergyBar(graphics, x + ENERGY_X, y + ENERGY_Y, ENERGY_W, ENERGY_H,
                this.menu.getEnergyStored(), this.menu.getMaxEnergyStored());

        // Center recessed bio-chamber photo viewport displaying real green sprout
        int bioX = x + 37;
        int bioY = y + 28;
        int bioW = 48;
        int bioH = 51;
        drawPhotoFrame(graphics, bioX, bioY, bioW, bioH);

        RenderSystem.enableBlend();
        boolean powered = this.menu.getEnergyStored() >= this.menu.getCurrentEnergyCost();
        if (!powered) {
            RenderSystem.setShaderColor(0.48f, 0.50f, 0.50f, 1.0f);
        }
        graphics.blit(TEX_SPROUT_BIO, bioX, bioY, bioW, bioH, 0.0f, 0.0f, 128, 128, 128, 128);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        // Subtle live growth-cycle line sweeping the sprout viewport
        int interval = Math.max(1, this.menu.getInterval());
        float progress = Math.max(0.0f, Math.min(1.0f, (float) this.menu.getTickCounter() / interval));
        if (powered) {
            int scanY = bioY + bioH - 2 - Math.round((bioH - 4) * progress);
            graphics.fill(bioX, scanY, bioX + bioW, scanY + 1, 0x884ADE80);
        }

        // Cycle progress bar right below bio-chamber
        drawVanillaHorizontalBar(graphics, bioX - 1, y + 83, bioW + 2, 6, progress, 0xFF4ADE80, 0xFF16A34A);

        // Vanilla recessed FE/t consumption pill below progress bar
        int pillX = bioX - 1;
        int pillY = y + 92;
        int pillW = bioW + 2;
        int pillH = 13;
        drawVanillaInset(graphics, pillX, pillY, pillW, pillH);
        String costStr = "-" + EnergyFormat.compact(this.menu.getCurrentEnergyCost()) + " FE/t";
        drawScaledCenteredText(graphics, Component.literal(costStr),
                pillX + pillW / 2, pillY + 3, pillW - 4, COLOR_TEXT_AMBER, false);

        // Vanilla recessed radius readout between [-] and [+]
        int cardX = x + 114;
        int cardY = y + 28;
        int cardW = 64;
        int cardH = 20;
        drawVanillaInset(graphics, cardX, cardY, cardW, cardH);

        int r = this.menu.getRadius();
        int dim = r * 2 + 1;
        Component radiusLabel = Component.translatable("gui.simplyadditions.radius_value", r, dim, dim);
        drawScaledCenteredText(graphics, radiusLabel, cardX + cardW / 2, cardY + 6, cardW - 6, COLOR_TEXT_PRIMARY, false);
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
            int usage = this.menu.getCurrentEnergyCost();
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("tooltip.simplyadditions.energy_stored",
                                    EnergyFormat.exact(stored), EnergyFormat.exact(max))
                            .withStyle(ChatFormatting.WHITE),
                    Component.translatable("tooltip.simplyadditions.energy_consumption",
                                    EnergyFormat.exact(usage))
                            .withStyle(ChatFormatting.YELLOW)
            ), mouseX, mouseY);
        }

        // Hovering the radius readout shows full 3D working zone height & GeOre multi-face boost
        int cardX = this.leftPos + 114;
        int cardY = this.topPos + 28;
        if (isMouseOverArea(mouseX, mouseY, cardX, cardY, 64, 20)) {
            MachineTier tier = this.menu.getTier();
            int dim = this.menu.getRadius() * 2 + 1;
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("tooltip.simplyadditions.accelerator.dimensions",
                                    dim, dim, tier.getAcceleratorHeight(),
                                    tier.getAcceleratorMinY(), tier.getAcceleratorMaxY())
                            .withStyle(ChatFormatting.AQUA),
                    Component.translatable("tooltip.simplyadditions.accelerator.geodes",
                                    tier.getAcceleratorGeodeSteps())
                            .withStyle(ChatFormatting.LIGHT_PURPLE)
            ), mouseX, mouseY);
        }
    }
}
