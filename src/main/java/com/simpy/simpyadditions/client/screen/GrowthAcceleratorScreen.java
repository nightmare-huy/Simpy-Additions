package com.simpy.simpyadditions.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.simpy.simpyadditions.SimpyAdditions;
import com.simpy.simpyadditions.menu.GrowthAcceleratorMenu;
import com.simpy.simpyadditions.network.CycleRedstoneModePayload;
import com.simpy.simpyadditions.network.SetRadiusPayload;
import com.simpy.simpyadditions.network.ToggleAreaRenderPayload;
import com.simpy.simpyadditions.util.EnergyFormat;
import com.simpy.simpyadditions.util.MachineTier;
import com.simpy.simpyadditions.util.RedstoneMode;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Futuristic GUI Screen for all 5 tiers of Mechanical Growth Accelerators.
 * Incorporates a real sunlit green sprout bio-chamber photo, real plasma-lightning FE bar,
 * and custom neon-bordered sci-fi buttons.
 */
public class GrowthAcceleratorScreen extends BaseMachineScreen<GrowthAcceleratorMenu> {
    private static final ResourceLocation TEX_SPROUT_BIO = SimpyAdditions.id("textures/gui/sprout_bio.png");

    private static final int ENERGY_X = 12;
    private static final int ENERGY_Y = 27;
    private static final int ENERGY_W = 18;
    private static final int ENERGY_H = 78;

    private FuturisticButton minusButton;
    private FuturisticButton plusButton;
    private FuturisticButton areaButton;
    private FuturisticButton redstoneButton;

    public GrowthAcceleratorScreen(GrowthAcceleratorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 212, 204);
        this.inventoryLabelX = GrowthAcceleratorMenu.PLAYER_INV_X;
        this.inventoryLabelY = 112;
    }

    @Override
    protected MachineTier getTier() {
        return this.menu.getTier();
    }

    @Override
    protected void init() {
        super.init();

        int accent = getTier().getAccentColor();
        int ctrlX = this.leftPos + 92;
        int ctrlW = 108;

        this.minusButton = this.addRenderableWidget(new FuturisticButton(
                ctrlX, this.topPos + 27, 20, 22,
                Component.literal("-"), accent,
                btn -> PacketDistributor.sendToServer(new SetRadiusPayload(this.menu.getBlockPos(), -1))
        ));

        this.plusButton = this.addRenderableWidget(new FuturisticButton(
                ctrlX + ctrlW - 20, this.topPos + 27, 20, 22,
                Component.literal("+"), accent,
                btn -> PacketDistributor.sendToServer(new SetRadiusPayload(this.menu.getBlockPos(), 1))
        ));

        this.areaButton = this.addRenderableWidget(new FuturisticButton(
                ctrlX, this.topPos + 55, ctrlW, 22,
                Component.empty(), accent,
                btn -> PacketDistributor.sendToServer(new ToggleAreaRenderPayload(this.menu.getBlockPos()))
        ));

        this.redstoneButton = this.addRenderableWidget(new FuturisticButton(
                ctrlX, this.topPos + 83, ctrlW, 22,
                Component.empty(), accent,
                btn -> PacketDistributor.sendToServer(new CycleRedstoneModePayload(this.menu.getBlockPos()))
        ));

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
            this.areaButton.setLedColor(showing ? 0xFF22C55E : 0xFFEF4444);
        }
        if (this.redstoneButton != null) {
            RedstoneMode mode = this.menu.getRedstoneMode();
            this.redstoneButton.setMessage(Component.translatable(
                    "gui.simpyadditions.redstone_mode",
                    mode.getDisplayName()
            ));
            int led = switch (mode) {
                case ALWAYS_ACTIVE -> 0xFF38BDF8;
                case HIGH_SIGNAL -> 0xFFEF4444;
                case LOW_SIGNAL -> 0xFFFACC15;
            };
            this.redstoneButton.setLedColor(led);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        int accent = getTier().getAccentColor();
        int accentRgb = accent & 0x00FFFFFF;

        drawFuturisticPanel(graphics, x, y, this.imageWidth, this.imageHeight, y + 109);
        drawPlayerInventorySlots(graphics,
                x + GrowthAcceleratorMenu.PLAYER_INV_X,
                y + GrowthAcceleratorMenu.PLAYER_INV_Y,
                y + GrowthAcceleratorMenu.HOTBAR_Y);

        // Left real-photo plasma lightning FE bar
        drawPlasmaEnergyBar(graphics, x + ENERGY_X, y + ENERGY_Y, ENERGY_W, ENERGY_H,
                this.menu.getEnergyStored(), this.menu.getMaxEnergyStored());

        // Center Bio-Chamber viewport displaying real sunlit green sprout photo
        int bioX = x + 37;
        int bioY = y + 27;
        int bioW = 48;
        int bioH = 52;
        drawGlassCard(graphics, bioX - 1, bioY - 1, bioW + 2, bioH + 2, 0xFF1F3830, false);

        RenderSystem.enableBlend();
        boolean powered = this.menu.getEnergyStored() >= this.menu.getCurrentEnergyCost();
        if (!powered) {
            RenderSystem.setShaderColor(0.45f, 0.50f, 0.52f, 1.0f);
        }
        graphics.blit(TEX_SPROUT_BIO, bioX, bioY, bioW, bioH, 0.0f, 0.0f, 128, 128, 128, 128);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        // Subtle animated holographic emerald scanline sweeping the bio-chamber
        int interval = Math.max(1, this.menu.getInterval());
        float progress = Math.max(0.0f, Math.min(1.0f, (float) this.menu.getTickCounter() / interval));
        if (powered) {
            int scanY = bioY + bioH - 2 - Math.round((bioH - 4) * progress);
            graphics.fill(bioX, scanY, bioX + bioW, scanY + 1, 0x994ADE80);
            graphics.fillGradient(bioX, scanY + 1, bioX + bioW, Math.min(bioY + bioH, scanY + 7), 0x384ADE80, 0x004ADE80);
        }
        // Subtle vignette edge + glowing emerald corner reticle
        drawThinBorder(graphics, bioX, bioY, bioW, bioH, 0x55000000);
        drawTechBrackets(graphics, bioX - 1, bioY - 1, bioW + 2, bioH + 2, 5, powered ? 0xFF4ADE80 : 0xFF475569);

        // Cycle progress laser bar right below bio-chamber
        int progX = bioX - 1;
        int progY = y + 83;
        int progW = bioW + 2;
        int progH = 6;
        drawGlassCard(graphics, progX, progY, progW, progH, 0xFF1E293B, false);
        int fillW = Math.round((progW - 2) * progress);
        if (fillW > 0) {
            graphics.fillGradient(progX + 1, progY + 1, progX + 1 + fillW, progY + progH - 1, 0xFF4ADE80, accent);
            graphics.fill(progX + fillW, progY + 1, progX + 1 + fillW, progY + progH - 1, 0xFFFFFFFF);
        }

        // Compact live FE/t consumption telemetry pill below progress bar
        int pillY = y + 92;
        int pillH = 13;
        drawGlassCard(graphics, progX, pillY, progW, pillH, 0x44000000 | accentRgb, false);
        String costStr = "-" + EnergyFormat.compact(this.menu.getCurrentEnergyCost()) + " FE/t";
        drawScaledCenteredText(graphics, Component.literal(costStr),
                progX + progW / 2, pillY + 3, progW - 4, 0xFFFACC15, false);

        // Holographic Radius readout between [-] and [+]
        int cardX = x + 114;
        int cardY = y + 27;
        int cardW = 64;
        int cardH = 22;
        drawGlassCard(graphics, cardX, cardY, cardW, cardH, 0x88000000 | accentRgb, true);

        int r = this.menu.getRadius();
        int dim = r * 2 + 1;
        Component radiusLabel = Component.translatable("gui.simpyadditions.radius_value", r, dim, dim);
        drawScaledCenteredText(graphics, radiusLabel, cardX + cardW / 2, cardY + 7, cardW - 6, COLOR_TEXT_PRIMARY, true);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);

        int barX = this.leftPos + ENERGY_X;
        int barY = this.topPos + ENERGY_Y;
        if (isMouseOverArea(mouseX, mouseY, barX - 2, barY - 2, ENERGY_W + 4, ENERGY_H + 4)) {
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
