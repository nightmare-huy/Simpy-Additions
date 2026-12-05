package com.nightmare.simplyadditions.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.blockentity.GrowthAcceleratorBlockEntity;
import com.nightmare.simplyadditions.util.AreaPreviewTracker;
import com.nightmare.simplyadditions.util.MachineTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Iterator;
import java.util.Set;

/**
 * Renders translucent 3D working-area bounding boxes and crisp tier-colored outlines
 * for every Growth Accelerator with "Show Working Area" enabled.
 */
@Mod.EventBusSubscriber(modid = SimplyAdditions.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GrowthAreaRenderer {
    private static final double MAX_RENDER_DISTANCE_SQR = 96.0 * 96.0;
    private static final double BOX_INFLATE = 0.004;

    private GrowthAreaRenderer() {
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }

        Set<BlockPos> tracked = AreaPreviewTracker.getTracked(level.dimension());
        if (tracked.isEmpty()) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        Vec3 camPos = event.getCamera().getPosition();
        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();

        boolean drewAny = false;
        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);

        Iterator<BlockPos> iterator = tracked.iterator();
        while (iterator.hasNext()) {
            BlockPos pos = iterator.next();
            if (!level.isLoaded(pos)) {
                iterator.remove();
                continue;
            }
            if (!(level.getBlockEntity(pos) instanceof GrowthAcceleratorBlockEntity be) || !be.isShowArea()) {
                iterator.remove();
                continue;
            }
            if (camPos.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > MAX_RENDER_DISTANCE_SQR) {
                continue;
            }

            MachineTier tier = be.getTier();
            int r = be.getRadius();
            double minX = pos.getX() - r - BOX_INFLATE;
            double minY = pos.getY() + tier.getAcceleratorMinY() - BOX_INFLATE;
            double minZ = pos.getZ() - r - BOX_INFLATE;
            double maxX = pos.getX() + r + 1.0 + BOX_INFLATE;
            double maxY = pos.getY() + tier.getAcceleratorMaxY() + 1.0 + BOX_INFLATE;
            double maxZ = pos.getZ() + r + 1.0 + BOX_INFLATE;

            float red = tier.getRed();
            float green = tier.getGreen();
            float blue = tier.getBlue();

            // Subtle breathing pulse on alpha so the area reads clearly in daylight and at night
            float pulse = 0.5f + 0.5f * (float) Math.sin((level.getGameTime() % 80) * (Math.PI * 2.0 / 80.0));
            float fillAlpha = 0.10f + 0.06f * pulse;

            // Translucent filled box
            VertexConsumer filledConsumer = bufferSource.getBuffer(RenderType.debugFilledBox());
            LevelRenderer.addChainedFilledBoxVertices(
                    poseStack, filledConsumer,
                    minX, minY, minZ, maxX, maxY, maxZ,
                    red, green, blue, fillAlpha
            );

            // Crisp outer wireframe outline
            VertexConsumer lineConsumer = bufferSource.getBuffer(RenderType.lines());
            LevelRenderer.renderLineBox(
                    poseStack, lineConsumer,
                    minX, minY, minZ, maxX, maxY, maxZ,
                    red, green, blue, 0.90f
            );

            // Subtle highlight around the accelerator block itself
            LevelRenderer.renderLineBox(
                    poseStack, lineConsumer,
                    pos.getX() - 0.01, pos.getY() - 0.01, pos.getZ() - 0.01,
                    pos.getX() + 1.01, pos.getY() + 1.01, pos.getZ() + 1.01,
                    1.0f, 1.0f, 1.0f, 0.70f
            );

            drewAny = true;
        }

        poseStack.popPose();

        if (drewAny) {
            bufferSource.endBatch(RenderType.debugFilledBox());
            bufferSource.endBatch(RenderType.lines());
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level && level.isClientSide) {
            AreaPreviewTracker.clearDimension(level.dimension());
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        AreaPreviewTracker.clearAll();
    }
}
