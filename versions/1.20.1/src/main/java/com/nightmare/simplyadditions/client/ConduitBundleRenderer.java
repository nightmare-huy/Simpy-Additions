package com.nightmare.simplyadditions.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nightmare.simplyadditions.SimplyAdditions;
import com.nightmare.simplyadditions.block.BaseConduitBlock;
import com.nightmare.simplyadditions.blockentity.ConduitBlockEntity;
import com.nightmare.simplyadditions.util.AlloyTier;
import com.nightmare.simplyadditions.util.ConduitSideMode;
import com.nightmare.simplyadditions.util.ConduitType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.Map;
import java.util.function.Function;

/**
 * Renders Ender IO-style multi-conduit bundles (2..4 simultaneous {@link ConduitType} cables inside one block).
 * Standalone single-conduit blocks continue to use fast baked multipart JSON models.
 */
public class ConduitBundleRenderer implements BlockEntityRenderer<ConduitBlockEntity> {
    private static final float PX = 1.0f / 16.0f;
    private static final float ARM_HALF = BaseConduitBlock.BUNDLE_ARM_HALF_PX; // 1.1 px -> 2.2 px sleek cable
    private static final float NODE_HALF = 1.35f; // 2.7 px tiny junction node
    private static final float COLLAR_HALF = 1.55f; // 3.1 px per-channel micro-collar
    private static final float COLLAR_DEPTH = 1.15f;
    private static final float PLATE_DEPTH = 0.55f;

    private static final ResourceLocation COLLAR_EXTRACT_TEX = SimplyAdditions.id("block/conduit_collar_extract");
    private static final ResourceLocation COLLAR_INSERT_TEX = SimplyAdditions.id("block/conduit_collar_insert");
    private static final Direction[] DIRECTIONS = Direction.values();

    public ConduitBundleRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(
            ConduitBlockEntity be,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        if (!be.isBundled()) {
            return;
        }

        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        Function<ResourceLocation, TextureAtlasSprite> atlas =
                Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        TextureAtlasSprite extractSprite = atlas.apply(COLLAR_EXTRACT_TEX);
        TextureAtlasSprite insertSprite = atlas.apply(COLLAR_INSERT_TEX);

        VertexConsumer vc = bufferSource.getBuffer(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose pose = poseStack.last();

        int[] endpointCounts = new int[6];

        for (Map.Entry<ConduitType, ConduitBlockEntity.ChannelData> entry : be.getChannels().entrySet()) {
            ConduitType type = entry.getKey();
            ConduitBlockEntity.ChannelData data = entry.getValue();
            TextureAtlasSprite pipeSprite = atlas.apply(pipeTexture(data.tier, type));

            // Collect which axes this channel uses so straight runs stay 100% collinear with zero kinks
            EnumSet<Direction.Axis> usedAxes = EnumSet.noneOf(Direction.Axis.class);
            for (Direction dir : DIRECTIONS) {
                ConduitSideMode mode = data.sideModes[dir.get3DDataValue()];
                if (mode.isConnected()) {
                    usedAxes.add(dir.getAxis());
                    if (mode.isEndpoint()) {
                        endpointCounts[dir.get3DDataValue()]++;
                    }
                }
            }

            if (usedAxes.isEmpty()) {
                // Isolated bundled stub: draw neat offset micro-node
                float[] nc = BaseConduitBlock.getBundleNodeCenterPx(type);
                drawHubBox(vc, pose, pipeSprite,
                        nc[0] - NODE_HALF, nc[1] - NODE_HALF, nc[2] - NODE_HALF,
                        nc[0] + NODE_HALF, nc[1] + NODE_HALF, nc[2] + NODE_HALF,
                        packedLight, packedOverlay);
                continue;
            }

            // Determine anchor hub center for this channel
            float[] anchor;
            if (usedAxes.size() == 1) {
                anchor = BaseConduitBlock.getBundleArmCenterPx(type, usedAxes.iterator().next());
                drawHubBox(vc, pose, pipeSprite,
                        anchor[0] - NODE_HALF, anchor[1] - NODE_HALF, anchor[2] - NODE_HALF,
                        anchor[0] + NODE_HALF, anchor[1] + NODE_HALF, anchor[2] + NODE_HALF,
                        packedLight, packedOverlay);
            } else {
                // Multi-axis corner / T-junction: place a hub on each active axis center and bridge cleanly
                anchor = BaseConduitBlock.getBundleNodeCenterPx(type);
                drawHubBox(vc, pose, pipeSprite,
                        anchor[0] - NODE_HALF, anchor[1] - NODE_HALF, anchor[2] - NODE_HALF,
                        anchor[0] + NODE_HALF, anchor[1] + NODE_HALF, anchor[2] + NODE_HALF,
                        packedLight, packedOverlay);
                for (Direction.Axis axis : usedAxes) {
                    float[] ac = BaseConduitBlock.getBundleArmCenterPx(type, axis);
                    drawBridge(vc, pose, pipeSprite, anchor, ac, ARM_HALF * 0.92f, packedLight, packedOverlay);
                    drawHubBox(vc, pose, pipeSprite,
                            ac[0] - NODE_HALF * 0.92f, ac[1] - NODE_HALF * 0.92f, ac[2] - NODE_HALF * 0.92f,
                            ac[0] + NODE_HALF * 0.92f, ac[1] + NODE_HALF * 0.92f, ac[2] + NODE_HALF * 0.92f,
                            packedLight, packedOverlay);
                }
            }

            // Draw each active arm + endpoint micro-collar or single-pipe transition elbow
            for (Direction dir : DIRECTIONS) {
                ConduitSideMode mode = data.sideModes[dir.get3DDataValue()];
                if (!mode.isConnected()) {
                    continue;
                }
                float[] ac = BaseConduitBlock.getBundleArmCenterPx(type, dir.getAxis());
                boolean connectToSingle = mode == ConduitSideMode.CONNECT && isAdjacentSingleConduit(level, pos.relative(dir), type);

                float armStart = mode.isEndpoint() ? COLLAR_DEPTH : (connectToSingle ? 1.6f : 0.0f);
                drawArm(vc, pose, pipeSprite, dir, ac, armStart, 8.0f, ARM_HALF, packedLight, packedOverlay);

                if (connectToSingle) {
                    // Sleek orthogonal transition right at the block seam into the centered standalone conduit
                    float seam = (dir.getAxisDirection() == Direction.AxisDirection.NEGATIVE) ? 1.1f : 14.9f;
                    float[] from = pointAlongAxis(ac, dir.getAxis(), seam);
                    float[] to = pointAlongAxis(new float[]{8.0f, 8.0f, 8.0f}, dir.getAxis(), seam);
                    drawBridge(vc, pose, pipeSprite, from, to, ARM_HALF * 0.92f, packedLight, packedOverlay);
                    drawArm(vc, pose, pipeSprite, dir, new float[]{8.0f, 8.0f, 8.0f}, 0.0f, 1.6f, ARM_HALF, packedLight, packedOverlay);
                } else if (mode.isEndpoint()) {
                    TextureAtlasSprite collarSprite = (mode == ConduitSideMode.EXTRACT) ? extractSprite : insertSprite;
                    drawCollar(vc, pose, collarSprite, dir, ac, 0.0f, COLLAR_DEPTH, COLLAR_HALF, packedLight, packedOverlay);
                }
            }
        }

        // Shared ultra-thin matte manifold backplate when 2+ conduits terminate on the exact same machine face
        for (Direction dir : DIRECTIONS) {
            if (endpointCounts[dir.get3DDataValue()] >= 2) {
                drawManifoldPlate(vc, pose, insertSprite, dir, packedLight, packedOverlay);
            }
        }
    }

    private static boolean isAdjacentSingleConduit(Level level, BlockPos neighborPos, ConduitType type) {
        if (level == null || !level.isLoaded(neighborPos)) {
            return false;
        }
        if (level.getBlockEntity(neighborPos) instanceof ConduitBlockEntity nbe) {
            return nbe.hasChannel(type) && !nbe.isBundled();
        }
        return false;
    }

    private static float[] pointAlongAxis(float[] base, Direction.Axis axis, float coord) {
        return switch (axis) {
            case X -> new float[]{coord, base[1], base[2]};
            case Y -> new float[]{base[0], coord, base[2]};
            case Z -> new float[]{base[0], base[1], coord};
        };
    }

    private static ResourceLocation pipeTexture(AlloyTier tier, ConduitType type) {
        return SimplyAdditions.id("block/conduit_" + tier.getSerializedName() + "_" + type.getId());
    }

    private static void drawBridge(
            VertexConsumer vc,
            PoseStack.Pose pose,
            TextureAtlasSprite sprite,
            float[] a,
            float[] b,
            float r,
            int light,
            int overlay
    ) {
        float x = a[0], y = a[1], z = a[2];
        if (Math.abs(b[0] - x) > 0.05f) {
            drawHubBox(vc, pose, sprite,
                    Math.min(x, b[0]) - r, y - r, z - r,
                    Math.max(x, b[0]) + r, y + r, z + r, light, overlay);
            x = b[0];
        }
        if (Math.abs(b[1] - y) > 0.05f) {
            drawHubBox(vc, pose, sprite,
                    x - r, Math.min(y, b[1]) - r, z - r,
                    x + r, Math.max(y, b[1]) + r, z + r, light, overlay);
            y = b[1];
        }
        if (Math.abs(b[2] - z) > 0.05f) {
            drawHubBox(vc, pose, sprite,
                    x - r, y - r, Math.min(z, b[2]) - r,
                    x + r, y + r, Math.max(z, b[2]) + r, light, overlay);
        }
    }

    private static void drawArm(
            VertexConsumer vc,
            PoseStack.Pose pose,
            TextureAtlasSprite sprite,
            Direction dir,
            float[] center,
            float distFromFace,
            float distToCenter,
            float r,
            int light,
            int overlay
    ) {
        float x0, y0, z0, x1, y1, z1;
        switch (dir) {
            case WEST -> {
                x0 = distFromFace; x1 = distToCenter;
                y0 = center[1] - r; y1 = center[1] + r;
                z0 = center[2] - r; z1 = center[2] + r;
            }
            case EAST -> {
                x0 = 16.0f - distToCenter; x1 = 16.0f - distFromFace;
                y0 = center[1] - r; y1 = center[1] + r;
                z0 = center[2] - r; z1 = center[2] + r;
            }
            case DOWN -> {
                x0 = center[0] - r; x1 = center[0] + r;
                y0 = distFromFace; y1 = distToCenter;
                z0 = center[2] - r; z1 = center[2] + r;
            }
            case UP -> {
                x0 = center[0] - r; x1 = center[0] + r;
                y0 = 16.0f - distToCenter; y1 = 16.0f - distFromFace;
                z0 = center[2] - r; z1 = center[2] + r;
            }
            case NORTH -> {
                x0 = center[0] - r; x1 = center[0] + r;
                y0 = center[1] - r; y1 = center[1] + r;
                z0 = distFromFace; z1 = distToCenter;
            }
            case SOUTH -> {
                x0 = center[0] - r; x1 = center[0] + r;
                y0 = center[1] - r; y1 = center[1] + r;
                z0 = 16.0f - distToCenter; z1 = 16.0f - distFromFace;
            }
            default -> {
                return;
            }
        }
        drawPipeBoxAlongAxis(vc, pose, sprite, dir.getAxis(), x0 * PX, y0 * PX, z0 * PX, x1 * PX, y1 * PX, z1 * PX, light, overlay);
    }

    private static void drawCollar(
            VertexConsumer vc,
            PoseStack.Pose pose,
            TextureAtlasSprite sprite,
            Direction dir,
            float[] center,
            float d0,
            float d1,
            float r,
            int light,
            int overlay
    ) {
        float x0, y0, z0, x1, y1, z1;
        switch (dir) {
            case WEST -> { x0 = d0; x1 = d1; y0 = center[1] - r; y1 = center[1] + r; z0 = center[2] - r; z1 = center[2] + r; }
            case EAST -> { x0 = 16 - d1; x1 = 16 - d0; y0 = center[1] - r; y1 = center[1] + r; z0 = center[2] - r; z1 = center[2] + r; }
            case DOWN -> { x0 = center[0] - r; x1 = center[0] + r; y0 = d0; y1 = d1; z0 = center[2] - r; z1 = center[2] + r; }
            case UP -> { x0 = center[0] - r; x1 = center[0] + r; y0 = 16 - d1; y1 = 16 - d0; z0 = center[2] - r; z1 = center[2] + r; }
            case NORTH -> { x0 = center[0] - r; x1 = center[0] + r; y0 = center[1] - r; y1 = center[1] + r; z0 = d0; z1 = d1; }
            case SOUTH -> { x0 = center[0] - r; x1 = center[0] + r; y0 = center[1] - r; y1 = center[1] + r; z0 = 16 - d1; z1 = 16 - d0; }
            default -> { return; }
        }
        drawFullSpriteBox(vc, pose, sprite, x0 * PX, y0 * PX, z0 * PX, x1 * PX, y1 * PX, z1 * PX,
                sprite.getU0(), sprite.getV0(), sprite.getU1(), sprite.getV1(), light, overlay);
    }

    private static void drawManifoldPlate(
            VertexConsumer vc,
            PoseStack.Pose pose,
            TextureAtlasSprite collarSprite,
            Direction dir,
            int light,
            int overlay
    ) {
        // Sample only the calm matte dark graphite rim (top 2 px of collar texture)
        float u0 = collarSprite.getU0();
        float u1 = collarSprite.getU1();
        float v0 = collarSprite.getV0();
        float v1 = collarSprite.getV(2.0);
        float lo = 4.6f * PX;
        float hi = 11.4f * PX;
        float d = PLATE_DEPTH * PX;
        switch (dir) {
            case WEST -> drawFullSpriteBox(vc, pose, collarSprite, 0, lo, lo, d, hi, hi, u0, v0, u1, v1, light, overlay);
            case EAST -> drawFullSpriteBox(vc, pose, collarSprite, 1 - d, lo, lo, 1, hi, hi, u0, v0, u1, v1, light, overlay);
            case DOWN -> drawFullSpriteBox(vc, pose, collarSprite, lo, 0, lo, hi, d, hi, u0, v0, u1, v1, light, overlay);
            case UP -> drawFullSpriteBox(vc, pose, collarSprite, lo, 1 - d, lo, hi, 1, hi, u0, v0, u1, v1, light, overlay);
            case NORTH -> drawFullSpriteBox(vc, pose, collarSprite, lo, lo, 0, hi, hi, d, u0, v0, u1, v1, light, overlay);
            case SOUTH -> drawFullSpriteBox(vc, pose, collarSprite, lo, lo, 1 - d, hi, hi, 1, u0, v0, u1, v1, light, overlay);
        }
    }

    /**
     * Draws a dark anodized junction node sampling rows 0..5 of the pipe texture (graphite + delicate tier hairline).
     */
    private static void drawHubBox(
            VertexConsumer vc,
            PoseStack.Pose pose,
            TextureAtlasSprite sprite,
            float x0px, float y0px, float z0px,
            float x1px, float y1px, float z1px,
            int light,
            int overlay
    ) {
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float vSide0 = sprite.getV0();
        float vSide1 = sprite.getV(5.0);
        float vCap0 = sprite.getV0();
        float vCap1 = sprite.getV(3.0);

        float x0 = x0px * PX, y0 = y0px * PX, z0 = z0px * PX;
        float x1 = x1px * PX, y1 = y1px * PX, z1 = z1px * PX;

        // UP (+Y)
        quad(vc, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, vCap0, u1, vCap1, false, 1.0f, 0, 1, 0, light, overlay);
        // DOWN (-Y)
        quad(vc, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, vCap0, u1, vCap1, false, 0.52f, 0, -1, 0, light, overlay);
        // NORTH (-Z)
        quad(vc, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, vSide0, u1, vSide1, false, 0.80f, 0, 0, -1, light, overlay);
        // SOUTH (+Z)
        quad(vc, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, vSide0, u1, vSide1, false, 0.80f, 0, 0, 1, light, overlay);
        // WEST (-X)
        quad(vc, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u0, vSide0, u1, vSide1, false, 0.64f, -1, 0, 0, light, overlay);
        // EAST (+X)
        quad(vc, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u0, vSide0, u1, vSide1, false, 0.64f, 1, 0, 0, light, overlay);
    }

    /**
     * Draws a cable segment with {@code u} oriented strictly along {@code axis} and {@code v} wrapping
     * across the cable cross-section (tier hairline + smooth continuous core filament).
     */
    private static void drawPipeBoxAlongAxis(
            VertexConsumer vc,
            PoseStack.Pose pose,
            TextureAtlasSprite sprite,
            Direction.Axis axis,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int light,
            int overlay
    ) {
        float u0 = sprite.getU0(), u1 = sprite.getU1();
        float v0 = sprite.getV0(), v1 = sprite.getV1();
        boolean rotUpDown = (axis == Direction.Axis.Z);
        boolean rotNS = (axis == Direction.Axis.Y);
        boolean rotEW = (axis == Direction.Axis.Y);

        // UP (+Y)
        quad(vc, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, rotUpDown, 1.0f, 0, 1, 0, light, overlay);
        // DOWN (-Y)
        quad(vc, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, rotUpDown, 0.52f, 0, -1, 0, light, overlay);
        // NORTH (-Z)
        quad(vc, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, v0, u1, v1, rotNS, 0.80f, 0, 0, -1, light, overlay);
        // SOUTH (+Z)
        quad(vc, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, v0, u1, v1, rotNS, 0.80f, 0, 0, 1, light, overlay);
        // WEST (-X)
        quad(vc, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u0, v0, u1, v1, rotEW, 0.64f, -1, 0, 0, light, overlay);
        // EAST (+X)
        quad(vc, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u0, v0, u1, v1, rotEW, 0.64f, 1, 0, 0, light, overlay);
    }

    private static void drawFullSpriteBox(
            VertexConsumer vc,
            PoseStack.Pose pose,
            TextureAtlasSprite ignored,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float u0, float v0, float u1, float v1,
            int light,
            int overlay
    ) {
        quad(vc, pose, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, u0, v0, u1, v1, false, 1.0f, 0, 1, 0, light, overlay);
        quad(vc, pose, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, u0, v0, u1, v1, false, 0.52f, 0, -1, 0, light, overlay);
        quad(vc, pose, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, u0, v0, u1, v1, false, 0.80f, 0, 0, -1, light, overlay);
        quad(vc, pose, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, u0, v0, u1, v1, false, 0.80f, 0, 0, 1, light, overlay);
        quad(vc, pose, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, u0, v0, u1, v1, false, 0.64f, -1, 0, 0, light, overlay);
        quad(vc, pose, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, u0, v0, u1, v1, false, 0.64f, 1, 0, 0, light, overlay);
    }

    private static void quad(
            VertexConsumer vc,
            PoseStack.Pose pose,
            float ax, float ay, float az,
            float bx, float by, float bz,
            float cx, float cy, float cz,
            float dx, float dy, float dz,
            float u0, float v0, float u1, float v1,
            boolean rotateUv90,
            float shade,
            float nx, float ny, float nz,
            int light,
            int overlay
    ) {
        var poseMat = pose.pose();
        var normalMat = pose.normal();
        if (!rotateUv90) {
            vc.vertex(poseMat, ax, ay, az).color(shade, shade, shade, 1.0f).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
            vc.vertex(poseMat, bx, by, bz).color(shade, shade, shade, 1.0f).uv(u0, v1).overlayCoords(overlay).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
            vc.vertex(poseMat, cx, cy, cz).color(shade, shade, shade, 1.0f).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
            vc.vertex(poseMat, dx, dy, dz).color(shade, shade, shade, 1.0f).uv(u1, v0).overlayCoords(overlay).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
        } else {
            vc.vertex(poseMat, ax, ay, az).color(shade, shade, shade, 1.0f).uv(u0, v1).overlayCoords(overlay).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
            vc.vertex(poseMat, bx, by, bz).color(shade, shade, shade, 1.0f).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
            vc.vertex(poseMat, cx, cy, cz).color(shade, shade, shade, 1.0f).uv(u1, v0).overlayCoords(overlay).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
            vc.vertex(poseMat, dx, dy, dz).color(shade, shade, shade, 1.0f).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(normalMat, nx, ny, nz).endVertex();
        }
    }
}
